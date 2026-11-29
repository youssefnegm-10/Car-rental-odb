@echo off
REM Usage: run.bat [gui|demo|test]   (needs JDK 8+; jars are downloaded into lib\)
if not exist lib mkdir lib
if not exist out mkdir out
if not exist lib\objectdb.jar curl -fsSL -o lib\objectdb.jar https://m2.objectdb.com/com/objectdb/objectdb/2.9.6/objectdb-2.9.6.jar
if not exist lib\javax.persistence-api-2.2.jar curl -fsSL -o lib\javax.persistence-api-2.2.jar https://repo1.maven.org/maven2/javax/persistence/javax.persistence-api/2.2/javax.persistence-api-2.2.jar
set CP=lib\objectdb.jar;lib\javax.persistence-api-2.2.jar
javac -cp %CP% -d out *.java
set MODE=%1
if "%MODE%"=="" set MODE=gui
if "%MODE%"=="gui" java -cp out;%CP% CarRentalApp
if "%MODE%"=="demo" java -cp out;%CP% Main
if "%MODE%"=="test" java -cp out;%CP% CrudTest
