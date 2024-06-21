set "name=FrontController"
set "package=util\*"

set "lib=E:\S4\Mr_Naina\SPRINT_S4\Sprint4\jar"


javac -d . -cp "%lib%\*;." java/*.java
md jar
jar -cvf jar/%name%.jar  %package%.class

pause
