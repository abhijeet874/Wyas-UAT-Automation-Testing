"""Turns Cucumber's rerun file (failed scenarios) into a cucumber.features value: "path.feature:10:15,other.feature:7"."""
import re
import sys
from urllib.parse import unquote

text = open(sys.argv[1], encoding="utf-8").read()
features = []
for uri, lines in re.findall(r"(\S+?\.feature)((?::\d+)+)", text):
    path = unquote(re.sub(r"^(file:(//)?|classpath:)", "", uri))
    if path.startswith("/") and "/src/test/resources/" in path:
        path = path[path.index("src/test/resources/"):]  # relative to the project, as mvn runs there
    features.append(path + lines)
print(",".join(features))
