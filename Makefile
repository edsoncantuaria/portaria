GRADLE = systemd-run --user --scope -p MemoryMax=2G -p MemorySwapMax=0 ./gradlew --no-daemon

.PHONY: check tools-test
check:
	$(GRADLE) :domain:test :app:testDebugUnitTest :app:lintDebug
	cd tools && npm test

tools-test:
	cd tools && npm test
