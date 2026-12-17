.PHONY: build run test
build:
	javac --release 17 -d out src/library/*.java
run: build
	java -cp out library.Main
test: build
	sh test.sh
