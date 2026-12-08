// Allure report settings: the report shows only the five modules of the WYAS UAT regression.
// The modules are picked by the scenario tags (@google, @import-file, @summary, @thoughts, @words-dictate).
const MODULES = new Set(["google", "import-file", "summary", "thoughts", "words-dictate"]);

export default {
    name: "WYAS UAT Automation",
    plugins: {
        awesome: {
            options: {
                reportName: "WYAS UAT Automation - Regression Results",
                singleFile: true,
                filter: (testResult) =>
                    (testResult.labels ?? []).some((label) => label.name === "tag" && MODULES.has(label.value)),
            },
        },
    },
};
