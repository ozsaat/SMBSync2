.PHONY: all verify audit check doctor clean help
.DEFAULT_GOAL := check

# byran-style convenience layer over scripts/
check:   ## doctor: environment + repo hygiene, no build
	bash scripts/doctor.sh

doctor: check
verify:  ## definition-of-done gates for the current change set
	bash scripts/verify.sh $(ARGS)

audit:   ## dependency/security scanner battery (non-blocking baseline)
	bash scripts/audit.sh

clean:
	rm -rf .verify .audit

help:   ## list available targets
	@grep -E '^[a-z-]+:.*?##' $(MAKEFILE_LIST) | sed 's/:[^#]*##/ — /'
