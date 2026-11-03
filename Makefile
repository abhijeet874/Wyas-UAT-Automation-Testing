# Shortcuts for running the mobile tests. Run "make help" to see them all.
#   make regression                     run the full suite
#   make release-check                  both regressions in one run + release verdict (can the build go live?)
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

.PHONY: help devices appium appium-stop check-appium check-phone test regression smoke login login-flows create-account recording import-file summary folders auto-summary device signup-links home-dashboard home-filter pending-generation recording-details recording-share recording-player recording-notes recording-long import-file-rules folder-rules folder-moves device-storage device-connection summary-custom speaker-diarization ask-one-recording search-recordings search-filters ask-one-chat ask-one-history delete-account-request diarization-setting app-tour tellone-regression release-check tellone-home tellone-dictate tellone-settings tellone-languages tellone-dictionary thoughts thoughts-rethink failures case list-cases \
        allure-report allure-report-build clean

help: ## Show this list
	@grep -E '^[a-zA-Z_-]+:.*## ' $(MAKEFILE_LIST) | awk 'BEGIN {FS = ":.*## "}; {printf "  make %-20s %s\n", $$1, $$2}'

# ---- Setup ----

devices: ## List phones connected over USB
	@adb devices -l

appium: ## Start the Appium server in this terminal (optional: every run starts it by itself)
	appium

# Starts Appium in the background if it is not running yet (log: appium.log), so a run needs only the phone.
check-appium:
	@if ! curl -sf $(APPIUM_URL)/status > /dev/null; then \
		echo "Appium is not running: starting it in the background (log: appium.log)"; \
		nohup appium > appium.log 2>&1 & \
		for i in $$(seq 1 30); do curl -sf $(APPIUM_URL)/status > /dev/null && break; sleep 1; done; \
		curl -sf $(APPIUM_URL)/status > /dev/null || { echo "Appium did not start; see appium.log"; exit 1; }; \
		echo "Appium is ready"; \
	fi

appium-stop: ## Stop an Appium server started in the background
	@pkill -f "node.*appium" && echo "Appium stopped" || echo "Appium was not running"

check-phone:
	@adb devices | grep -qw 'device$$' || { echo "No phone found. Plug it in over USB, unlock it, and allow USB debugging. Check with: make devices"; exit 1; }

# ---- Running tests (old results are wiped before every run) ----

# Keeps the Mac awake while tests run (screen may lock, the run goes on); ends with the run. macOS only.
KEEP_AWAKE := $(shell command -v caffeinate >/dev/null 2>&1 && echo caffeinate -dims)

test: check-phone check-appium ## Run scenarios (optional: TAGS="@smoke" NAME="..." UDID=xxxx)
	$(KEEP_AWAKE) mvn clean test $(MVN_ARGS)

regression: ## Full suite: every module listed below, in one run
	@$(MAKE) test UDID="$(UDID)" MODULES=" \
		login \
		login-flows \
		create-account \
		recording \
		import-file \
		summary \
		folders \
		auto-summary \
		device \
		signup-links \
		home-dashboard \
		home-filter \
		pending-generation \
		recording-details \
		recording-share \
		recording-player \
		recording-notes \
		recording-long \
		import-file-rules \
		folder-rules \
		folder-moves \
		device-storage \
		device-connection \
		summary-custom \
		speaker-diarization \
		ask-one-recording \
		search-recordings \
		search-filters \
		ask-one-chat \
		ask-one-history \
		delete-account-request \
		diarization-setting \
		app-tour \
	"

smoke: ## Quick check: log in with the test account and reach Home (1 scenario)
	@$(MAKE) test TAGS="@smoke" UDID="$(UDID)"

login: ## Login module: valid/invalid login, Log In button state, show password, Forgot Password (10 scenarios)
	@$(MAKE) test TAGS="@login" UDID="$(UDID)"

login-flows: ## Login flows module: welcome/sign-in screens, log out, stay logged in, Forgot Password (7 scenarios)
	@$(MAKE) test TAGS="@login-flows" UDID="$(UDID)"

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

signup-links: ## Sign-up links: Terms and Conditions, Privacy Policy open in a browser (2 scenarios)
	@$(MAKE) test TAGS="@signup-links" UDID="$(UDID)"

home-dashboard: ## Home dashboard: device name + battery, Pending Import/Generation counts match their lists (3 scenarios, needs the device)
	@$(MAKE) test TAGS="@home-dashboard" UDID="$(UDID)"

home-filter: ## Home filter: date range From/To, filter to today, Clear (3 scenarios)
	@$(MAKE) test TAGS="@home-filter" UDID="$(UDID)"

pending-generation: ## Pending Generation: Tap to Generate, Generate All of whatever waits (2 scenarios, AI tokens; skips above generateAllMaxWaiting)
	@$(MAKE) test TAGS="@pending-generation" UDID="$(UDID)"

recording-details: ## Recording details: date/length/source, menu, No Transcript Yet, rename, delete, delete from device (6 scenarios, needs the device)
	@$(MAKE) test TAGS="@recording-details" UDID="$(UDID)"

recording-share: ## Recording share: audio, link, transcript as PDF (2 scenarios, AI tokens once)
	@$(MAKE) test TAGS="@recording-share and not @wip" UDID="$(UDID)"

recording-player: ## Recording player: play, pause, seek (3 scenarios)
	@$(MAKE) test TAGS="@recording-player" UDID="$(UDID)"

recording-notes: ## Recording notes: note while recording, Notes tab (2 scenarios)
	@$(MAKE) test TAGS="@recording-notes" UDID="$(UDID)"

recording-long: ## Recording long: 30 s recording, screen off (locks the phone 20 s), background (3 scenarios)
	@$(MAKE) test TAGS="@recording-long" UDID="$(UDID)"

import-file-rules: ## Import File rules: .txt greyed out, fake .m4a fails, same file twice (3 scenarios)
	@$(MAKE) test TAGS="@import-file-rules" UDID="$(UDID)"

folder-rules: ## Folder rules: No Folders Yet (skips if the account has folders), count updates, duplicate / empty name refused (4 scenarios)
	@$(MAKE) test TAGS="@folder-rules" UDID="$(UDID)"

folder-moves: ## Folder moves: folder to folder, Move to Home, search inside a folder, folder colour (4 scenarios)
	@$(MAKE) test TAGS="@folder-moves" UDID="$(UDID)"

device-storage: ## Device storage: serial number, files list, app recording on the device, delete a file (4 scenarios, needs the device; skips without)
	@$(MAKE) test TAGS="@device-storage" UDID="$(UDID)"

device-connection: ## Device connection: disconnect + reconnect, Hide Device on/off (2 scenarios, needs the device; skips without)
	@$(MAKE) test TAGS="@device-connection" UDID="$(UDID)"

summary-custom: ## Custom summaries: Custom Generate prompt, Hindi (2 ways), several summaries, Try Again (5 scenarios, ~9 AI generations)
	@$(MAKE) test TAGS="@summary-custom" UDID="$(UDID)"

speaker-diarization: ## Speaker Diarization: transcript split by speaker, setting restored after (1 scenario, 1 AI generation)
	@$(MAKE) test TAGS="@speaker-diarization" UDID="$(UDID)"

ask-one-recording: ## Ask One about a recording: answer comes from the test audio (1 scenario, 2 AI uses)
	@$(MAKE) test TAGS="@ask-one-recording" UDID="$(UDID)"

search-recordings: ## Search by name: find the test recording, "No Recordings Found", clear with ✕ (3 scenarios)
	@$(MAKE) test TAGS="@search-recordings" UDID="$(UDID)"

search-filters: ## Search filters: Transcriptions, Summaries, Folders (3 scenarios, 2 AI generations)
	@$(MAKE) test TAGS="@search-filters" UDID="$(UDID)"

ask-one-chat: ## Ask One: question and answer, Send disabled when empty (2 scenarios, 1 AI answer)
	@$(MAKE) test TAGS="@ask-one-chat" UDID="$(UDID)"

ask-one-history: ## Ask One Chat History: opens, New Chat, Archived, close (4 scenarios, 2 AI answers)
	@$(MAKE) test TAGS="@ask-one-history" UDID="$(UDID)"

delete-account-request: ## Profile: Delete account request on a NEW temporary account, email arrives, link never opened (1 scenario)
	@$(MAKE) test TAGS="@delete-account-request" UDID="$(UDID)"

diarization-setting: ## Settings: Speaker Diarization on/off kept after relaunch, restored after (1 scenario)
	@$(MAKE) test TAGS="@diarization-setting" UDID="$(UDID)"

app-tour: ## General: Home app tour Continue to Finish, and Skip, each on a NEW temporary account (2 scenarios)
	@$(MAKE) test TAGS="@app-tour" UDID="$(UDID)"

tellone-regression: ## TellOne + Thoughts suite (separate from regression): the 7 modules below, in one run
	@$(MAKE) test UDID="$(UDID)" MODULES=" \
		tellone-home \
		tellone-dictate \
		tellone-settings \
		tellone-languages \
		tellone-dictionary \
		thoughts \
		thoughts-rethink \
	"

release-check: ## regression + tellone-regression modules (listed below) in one run (failed tests are NOT run again), then a release verdict (READY / CHECK FIRST / NOT READY) + reports
	@rm -f target/rerun.txt target/first-run.xml target/first-rerun.txt
	-@$(MAKE) test UDID="$(UDID)" MODULES=" \
		login \
		login-flows \
		create-account \
		recording \
		import-file \
		summary \
		folders \
		auto-summary \
		device \
		signup-links \
		home-dashboard \
		home-filter \
		pending-generation \
		recording-details \
		recording-share \
		recording-player \
		recording-notes \
		recording-long \
		import-file-rules \
		folder-rules \
		folder-moves \
		device-storage \
		device-connection \
		summary-custom \
		speaker-diarization \
		ask-one-recording \
		search-recordings \
		search-filters \
		ask-one-chat \
		ask-one-history \
		delete-account-request \
		diarization-setting \
		app-tour \
		tellone-home \
		tellone-dictate \
		tellone-settings \
		tellone-languages \
		tellone-dictionary \
		thoughts \
		thoughts-rethink \
	"
	@cp target/surefire-reports/TEST-runners.TestRunner.xml target/first-run.xml 2>/dev/null || true
	@cp target/rerun.txt target/first-rerun.txt 2>/dev/null || true
	@python3 scripts/release_verdict.py

tellone-home: ## TellOne tab: week total, day bars, empty History, filter sheet, Manage (5 scenarios)
	@$(MAKE) test TAGS="@tellone-home" UDID="$(UDID)"

tellone-dictate: ## TellOne Dictate screen: parts, Copy disabled/enabled, clipboard, style chip (4 scenarios)
	@$(MAKE) test TAGS="@tellone-dictate" UDID="$(UDID)"

tellone-settings: ## TellOne settings: from Profile, style, Auto cleanup, history switches, bubble & keyboard (7 scenarios)
	@$(MAKE) test TAGS="@tellone-settings" UDID="$(UDID)"

tellone-languages: ## TellOne languages: English+Hindi+Hinglish saved, search, Auto-detect, none not allowed (4 scenarios)
	@$(MAKE) test TAGS="@tellone-languages" UDID="$(UDID)"

tellone-dictionary: ## TellOne Personal Dictionary: add, Add disabled, heard-as, search, delete (5 scenarios)
	@$(MAKE) test TAGS="@tellone-dictionary" UDID="$(UDID)"

thoughts: ## Thoughts: tab parts, empty message, add, empty not saved, words + formatting, rename, delete, search (8 scenarios)
	@$(MAKE) test TAGS="@thoughts" UDID="$(UDID)"

thoughts-rethink: ## Thoughts Rethink (5 AI generations): Shorten it + V1 + AI title, 3 chips, own instruction (3 scenarios)
	@$(MAKE) test TAGS="@thoughts-rethink" UDID="$(UDID)"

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
