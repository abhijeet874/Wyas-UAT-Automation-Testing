# Shortcuts for running the mobile tests. Run "make help" to see them all.
#   make regression                     run the full suite
#   make login / make create-account    run one module
#   make case NAME="Wrong password"    run scenarios whose name contains this text (see: make list-cases)
#   make test TAGS="@smoke"             run scenarios with a tag
#   add UDID=60b03ed9 to any run to pick a phone (see: make devices)

APPIUM_URL ?= http://127.0.0.1:4723

TAGS ?=
NAME ?=
UDID ?=

# MODULES="login create-account" runs those modules (their @tags), skipping @wip
empty :=
space := $(empty) $(empty)
ifneq ($(strip $(MODULES)),)
TAGS := ($(subst $(space), or ,$(addprefix @,$(strip $(MODULES))))) and not @wip
endif

MVN_ARGS :=
ifneq ($(strip $(TAGS)),)
MVN_ARGS += -Dcucumber.filter.tags="$(TAGS)"
endif
ifneq ($(strip $(NAME)),)
MVN_ARGS += -Dcucumber.filter.name="$(NAME)"
endif
ifneq ($(strip $(UDID)),)
MVN_ARGS += -Dudid=$(UDID)
endif

.PHONY: help devices appium check-appium check-phone test regression smoke login create-account recording import-file summary folders auto-summary device failures case list-cases \
        allure-report allure-report-build clean

help: ## Show this list
	@grep -E '^[a-zA-Z_-]+:.*## ' $(MAKEFILE_LIST) | awk 'BEGIN {FS = ":.*## "}; {printf "  make %-20s %s\n", $$1, $$2}'

# ---- Setup ----

devices: ## List phones connected over USB
	@adb devices -l

appium: ## Start the Appium server (keep this terminal open)
	appium

check-appium:
	@curl -sf $(APPIUM_URL)/status > /dev/null || { echo "Appium is not running. Start it in another terminal with: make appium"; exit 1; }

check-phone:
	@adb devices | grep -qw 'device$$' || { echo "No phone found. Plug it in over USB, unlock it, and allow USB debugging. Check with: make devices"; exit 1; }

# ---- Running tests (old results are wiped before every run) ----

test: check-phone check-appium ## Run scenarios (optional: TAGS="@smoke" NAME="..." UDID=xxxx)
	mvn clean test $(MVN_ARGS)

regression: ## Full suite: every module listed below, in one run
	@$(MAKE) test UDID="$(UDID)" MODULES=" \
		login \
		create-account \
		recording \
		import-file \
		summary \
		folders \
		auto-summary \
		device \
	"

smoke: ## Quick check: log in with the test account and reach Home (1 scenario)
	@$(MAKE) test TAGS="@smoke" UDID="$(UDID)"

login: ## Login module: valid/invalid login, Log In button state, show password, Forgot Password (10 scenarios)
	@$(MAKE) test TAGS="@login" UDID="$(UDID)"

create-account: ## Create Account module: sign-up with emailed OTP (mail.tm), form errors, Sign Up button state (7 scenarios)
	@$(MAKE) test TAGS="@create-account" UDID="$(UDID)"

recording: ## Recording module: record with the phone mic, pause/resume, delete, cancel delete (3 scenarios)
	@$(MAKE) test TAGS="@recording" UDID="$(UDID)"

import-file: ## Import File module: copy a test audio file to the phone and import it (1 scenario)
	@$(MAKE) test TAGS="@import-file" UDID="$(UDID)"

summary: ## Summary module: Auto summary, transcript, Add New custom summary, no summary for noise (2 scenarios, uses AI tokens)
	@$(MAKE) test TAGS="@summary" UDID="$(UDID)"

folders: ## Folders module: create, cancel, rename, move a recording in, delete folder with/without its recordings (5 scenarios)
	@$(MAKE) test TAGS="@folders" UDID="$(UDID)"

auto-summary: ## Auto Generate Summary setting: off → upload waits, on → upload summarised by itself (2 scenarios, uses AI tokens)
	@$(MAKE) test TAGS="@auto-summary" UDID="$(UDID)"

device: ## Device module: forget the Bluetooth device and pair it again by serial (1 scenario)
	@$(MAKE) test TAGS="@device" UDID="$(UDID)"

case: ## Run scenarios whose name contains NAME, e.g. make case NAME="Wrong password"
	@test -n "$(NAME)" || { echo 'Give a scenario name, e.g. make case NAME="Wrong password" (see: make list-cases)'; exit 1; }
	@$(MAKE) test NAME="$(NAME)" UDID="$(UDID)"

list-cases: ## List every scenario name, grouped by feature file
	@for f in $$(find src/test/resources/features -name '*.feature' | sort); do \
		echo "$$f"; grep -E '^\s*Scenario' $$f | sed -E 's/^\s*Scenario( Outline)?: */    /'; \
	done

# ---- Reports ----

failures: ## Print why each test of the last run failed (cause, step, screen, app version) — paste into bug reports
	@test -f target/failure-summary.txt && cat target/failure-summary.txt || echo "No failures in the last run."

allure-report: ## Open the Allure report of the last run only (Ctrl+C to stop)
	@test -d target/allure-results || { echo "No test results yet. Run: make test"; exit 1; }
	mvn -q allure:serve

allure-report-build: ## Save the last run's Allure report into target/site/allure-maven-plugin
	@test -d target/allure-results || { echo "No test results yet. Run: make test"; exit 1; }
	mvn -q allure:report

clean: ## Delete build output and old reports
	mvn clean
