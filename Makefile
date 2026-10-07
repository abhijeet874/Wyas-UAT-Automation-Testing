# Shortcuts for running the mobile tests. Run "make help" to see them all.
#   make test                      run every scenario
#   make test TAGS="@smoke"        run scenarios with a tag
#   make test UDID=60b03ed9        run on a specific phone (see: make devices)

APPIUM_URL ?= http://127.0.0.1:4723
TAGS ?=
UDID ?=

MVN_ARGS :=
ifneq ($(strip $(TAGS)),)
MVN_ARGS += -Dcucumber.filter.tags="$(TAGS)"
endif
ifneq ($(strip $(UDID)),)
MVN_ARGS += -Dudid=$(UDID)
endif

.PHONY: help devices appium check-appium test smoke report report-build clean

help: ## Show this list
	@grep -E '^[a-zA-Z_-]+:.*## ' $(MAKEFILE_LIST) | awk 'BEGIN {FS = ":.*## "}; {printf "  make %-14s %s\n", $$1, $$2}'

devices: ## List phones connected over USB
	@adb devices -l

appium: ## Start the Appium server (keep this terminal open)
	appium

check-appium:
	@curl -sf $(APPIUM_URL)/status > /dev/null || { echo "Appium is not running. Start it in another terminal with: make appium"; exit 1; }

test: check-appium ## Run scenarios (optional: TAGS="@smoke" UDID=xxxx)
	mvn clean test $(MVN_ARGS)

smoke: ## Run only @smoke scenarios
	@$(MAKE) test TAGS="@smoke"

report: ## Open the Allure report of the last run in the browser
	mvn allure:serve

report-build: ## Build the Allure report into target/site/allure-maven-plugin
	mvn allure:report

clean: ## Delete build output and old reports
	mvn clean
