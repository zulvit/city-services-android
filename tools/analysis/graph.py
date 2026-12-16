"""Rebuild file and module dependency graphs from Kotlin sources. Python 3.10+."""
import argparse
import json
import re
import subprocess
from collections import defaultdict
from html import escape
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
OUT = ROOT / "docs" / "graphs"
BASELINE = "6412dc2cfca7254918bc08f4a9442a761717bc6d"
PREFIX = "ru.course.cityservices."


def sources(ref):
    """Include checked-in baseline or working files, including untracked sources."""
    def git(*args):
        return subprocess.check_output(["git", *args], cwd=ROOT).decode("utf-8-sig")

    def read(path):
        return git("show", f"{ref}:{path}") if ref else (ROOT / path).read_text("utf-8-sig")

    modules = re.findall(r'":([\w-]+)"', read("settings.gradle.kts"))
    builds = {m: read(f"{m}/build.gradle.kts") for m in modules}
    files = {}
    for module in modules:
        folder = f"{module}/src/main"
        if ref:
            paths = git("ls-tree", "-r", "--name-only", ref, folder).splitlines()
        else:
            paths = [p.relative_to(ROOT).as_posix() for p in (ROOT / folder).rglob("*.kt")]
        files.update({p: read(p) for p in paths if p.endswith(".kt")})
    return builds, dict(sorted(files.items()))


COMMENT_OR_LITERAL = re.compile(r'//[^\n]*|/\*.*?\*/|""".*?"""|"(?:\\.|[^"\\])*"|\'(?:\\.|[^\'\\])*\'', re.S)
DECLARATION = re.compile(
    r"^(?:@[\w.]+(?:\([^\n]*?\))?[ \t]+)*"
    r"(?:(?:public|internal|open|sealed|abstract|data|enum|annotation|value|inline|suspend|fun|const)\s+)*"
    r"(?:interface|class|typealias|object|fun|val|var)\s+(?:<[^>\n]+>\s+)?(?:[\w.<>?]+\.)?(\w+)", re.M
)
IMPORT = re.compile(r"^import\s+([\w.*]+)", re.M)


def analyse(builds, files):
    modules = {
        m: sorted(set(re.findall(r'\bproject\(\s*":([\w-]+)"', re.sub(r"//[^\n]*", "", code))))
        for m, code in builds.items()
    }
    clean = {file: COMMENT_OR_LITERAL.sub(" ", code) for file, code in files.items()}
    packages = {}
    owners = defaultdict(lambda: defaultdict(set))
    for file, code in clean.items():
        package = re.search(r"^package\s+([\w.]+)", code, re.M).group(1)
        packages[file] = package
        for name in DECLARATION.findall(code):
            owners[package][name].add(file)

    imports, peers, unresolved = {}, {}, []
    count = 0
    for file, code in clean.items():
        body = re.sub(r"^(?:package|import)\s+[^\n]+", "", code, flags=re.M)
        tokens = set(re.findall(r"\b\w+\b", body))

        def matches(package):
            return {p for name in tokens & owners[package].keys() for p in owners[package][name]}

        targets = set()
        for symbol in IMPORT.findall(code):
            if not symbol.startswith(PREFIX):
                continue
            package, _, name = symbol.rpartition(".")
            if symbol.removeprefix(PREFIX).split(".")[0] in ("R", "BuildConfig"):
                continue
            count += 1
            found = matches(package) if name == "*" else owners[package].get(name)
            if not found:
                unresolved.append(f"{file}: {symbol}")
            else:
                targets.update(found)
        imports[file] = sorted(targets - {file})
        peers[file] = sorted(matches(packages[file]) - targets - {file})
    return dict(modules=modules, importLines=count, imports=imports, peers=peers, unresolved=unresolved)


def components(graph):
    """Mutually reachable vertices form a strongly connected component."""
    def reachable(vertex):
        seen, pending = set(), [vertex]
        while pending:
            node = pending.pop()
            if node not in seen:
                seen.add(node)
                pending.extend(graph[node])
        return seen

    reach = {node: reachable(node) for node in graph}
    groups = {tuple(sorted(target for target in targets if node in reach[target]))
              for node, targets in reach.items()}
    return sorted(group for group in groups if len(group) > 1 or group[0] in graph[group[0]])


def metrics(graph):
    return dict(
        vertices=len(graph),
        edges=sum(map(len, graph.values())),
        cycles=components(graph),
        incoming={node: sum(node in targets for targets in graph.values()) for node in graph},
        outgoing={node: len(targets) for node, targets in graph.items()},
    )


def label(path):
    return f"{path.split('/')[0]} / {Path(path).stem}"


def matrix(model, heading):
    """An adjacency matrix keeps every edge readable, even for dense subgraphs."""
    nodes = list(model["imports"])
    step = 25
    left = max(220, max(map(len, map(label, nodes))) * 9 + 12)
    top = left + 85
    side = step * len(nodes)
    width = max(left + side + 55, 790)
    height = top + side + 48
    items = [
        f'<svg xmlns="http://www.w3.org/2000/svg" width="{width}" height="{height}" '
        f'viewBox="0 0 {width} {height}" font-family="Arial, sans-serif" font-size="14" fill="#162844">',
        f'<title>{heading}. Строка зависит от столбца</title>',
        f'<rect width="{width}" height="{height}" fill="white"/>',
        f'<text x="16" y="30" font-size="21" font-weight="bold">{heading}</text>',
        '<text x="16" y="56">Строка зависит от столбца</text>',
        '<circle cx="235" cy="51" r="7" fill="#147260"/><text x="250" y="56">Внутренний импорт</text>',
        '<circle cx="428" cy="51" r="6" fill="white" stroke="#356192" stroke-width="2"/>'
        '<text x="442" y="56">Ссылка внутри пакета без импорта</text>',
    ]
    summary = model["metrics"]
    stats = [
        ("Файлов Kotlin", len(nodes)),
        ("Рёбер импорта", summary["imports"]["edges"]),
        ("Связей без import", sum(map(len, model["peers"].values()))),
        ("Циклических групп", len(summary["withPeers"]["cycles"])),
    ]
    for i, (name, value) in enumerate(stats):
        y = top - 118 + 28 * i
        items.append(f'<text x="16" y="{y}">{name}</text>')
        items.append(f'<text x="{left-34}" y="{y}" text-anchor="end" font-weight="bold">{value}</text>')
    items.append(f'<text x="{left-10}" y="{top+side+25}" text-anchor="end">Входящие импорты</text>')
    items.append(f'<text transform="translate({left+side+30} {top-8}) rotate(-90)">Исходящие импорты</text>')
    incoming = summary["imports"]["incoming"]
    outgoing = summary["imports"]["outgoing"]
    max_in, max_out = max(incoming.values()), max(outgoing.values())
    for i, file in enumerate(nodes):
        x, y = left + step * i, top + step * i
        if i % 2 == 0:
            items.append(f'<rect x="0" y="{y}" width="{left + side}" height="{step}" fill="#f2f6fa"/>')
        name = escape(label(file))
        items.append(f'<text x="{left-10}" y="{y+17}" text-anchor="end">{name}</text>')
        items.append(f'<text transform="translate({x+17} {top-8}) rotate(-90)">{name}</text>')
        items.append(f'<rect x="{x}" y="{y}" width="{step}" height="{step}" fill="#dee6eb"/>')
        for value, maximum, tx, ty in (
            (incoming[file], max_in, x + 12.5, top + side + 25),
            (outgoing[file], max_out, left + side + 25, y + 17),
        ):
            style = 'fill="#126757" font-weight="bold"' if value and value == maximum else ''
            items.append(f'<text x="{tx}" y="{ty}" text-anchor="middle" {style}>{value}</text>')
    for i in range(len(nodes) + 1):
        x, y = left + step * i, top + step * i
        items.append(f'<path d="M{x} {top}v{side}M{left} {y}h{side}" stroke="#cdd8df"/>')
    for kind, style in [
        ("imports", 'r="7" fill="#147260"'),
        ("peers", 'r="6" fill="white" stroke="#356192" stroke-width="2"'),
    ]:
        for file, destinations in model[kind].items():
            y = top + step * nodes.index(file) + 12.5
            for dest in destinations:
                x = left + step * nodes.index(dest) + 12.5
                title = escape(f"{file} → {dest}")
                items.append(f'<circle cx="{x}" cy="{y}" {style}><title>{title}</title></circle>')
    return "\n".join(items + ["</svg>\n"])


def dot(model, graph):
    lines = ["digraph {", "  rankdir=LR;", "  node [shape=box];"]
    for source, targets in model[graph].items():
        name = ":" + source if graph == "modules" else label(source)
        lines.append(f'  "{source}" [label="{name}"];')
        lines.extend(f'  "{source}" -> "{target}";' for target in targets)
    return "\n".join(lines + ["}\n"])


def generate(ref):
    model = analyse(*sources(ref))
    full = {k: v + model["peers"][k] for k, v in model["imports"].items()}
    name = "before" if ref else "after"
    heading = "Исходная версия Kotlin" if ref else "После реорганизации"
    model["ref"] = ref
    model["metrics"] = {key: metrics(model[key]) for key in ("imports", "modules")}
    model["metrics"]["withPeers"] = metrics(full)
    OUT.mkdir(parents=True, exist_ok=True)
    for kind in ("imports", "modules"):
        (OUT / f"{name}-{kind}.dot").write_text(dot(model, kind), encoding="utf-8", newline="\n")
    (OUT / f"{name}.svg").write_text(matrix(model, heading), encoding="utf-8", newline="\n")
    text = json.dumps(model, ensure_ascii=False, indent=2)
    (OUT / f"{name}.json").write_text(text + "\n", encoding="utf-8", newline="\n")
    print(heading, "—", model["importLines"], "внутренних импортов")
    for graph, summary in model["metrics"].items():
        print(graph, "вершин", summary["vertices"], "рёбер", summary["edges"], "циклы", summary["cycles"])
    for issue in model["unresolved"]:
        print("Импорт без найденного объявления:", issue)


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--current-only", action="store_true", help="No Git history required")
    args = parser.parse_args()
    if not args.current_only:
        generate(BASELINE)
    generate(None)
