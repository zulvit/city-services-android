import unittest
from graph import PREFIX, analyse, components


class AnalysisTest(unittest.TestCase):
    def test_import_alias_constants_and_comments(self):
        source = {
            "Models.kt": f"package {PREFIX}model\ndata class City(val id: Long)\nconst val LIMIT = 9",
            "Home.kt": f"""package {PREFIX}ui
import {PREFIX}model.City as Town
import {PREFIX}model.LIMIT
import {PREFIX}R
// import {PREFIX}missing.Something
/*
import {PREFIX}missing.SomethingElse
*/
@Composable fun Home() {{ Display(Town(LIMIT)) }}
""",
            "Text.kt": f'package {PREFIX}ui\nfun Display(town: Any) = "Home"'
        }
        model = analyse({}, source)
        self.assertEqual(model["importLines"], 2)
        self.assertEqual(model["imports"]["Home.kt"], ["Models.kt"])
        self.assertEqual(model["peers"]["Home.kt"], ["Text.kt"])
        self.assertEqual(model["peers"]["Text.kt"], [])
        self.assertEqual(model["unresolved"], [])

    def test_wildcard_excludes_unreferenced_names(self):
        source = {
            "Used.kt": f"package {PREFIX}support\ninternal fun String.titleCase() = uppercase()",
            "Other.kt": f"package {PREFIX}support\nclass Other",
            "Page.kt": f'package {PREFIX}ui\nimport {PREFIX}support.*\nval title = "Other".titleCase()'
        }
        self.assertEqual(analyse({}, source)["imports"]["Page.kt"], ["Used.kt"])

    def test_module_cycle_does_not_include_transitive_clients(self):
        model = analyse({
            "app": 'implementation(project(":domain")) // implementation(project(":ignored"))',
            "domain": 'implementation(project(":data"))',
            "data": 'implementation(project(":domain"))',
        }, {})
        self.assertEqual(components(model["modules"]), [("data", "domain")])


if __name__ == "__main__":
    unittest.main()
