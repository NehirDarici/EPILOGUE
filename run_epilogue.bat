@echo off
chcp 65001 >nul
title EPILOGUE - Sosyal Kutuphane ve Kitap Inceleme Platformu
cd /d "%~dp0"

set "JDK_BIN=C:\Users\nehir\.jdks\ms-21.0.9\bin"
if not exist "%JDK_BIN%\java.exe" (
    set "JDK_BIN=C:\Users\nehir\.jdks\openjdk-25\bin"
)

if exist "%JDK_BIN%\javac.exe" (
    echo [EPILOGUE] Java kaynak dosyalari derleniyor...
    if not exist "out\classes" mkdir "out\classes"
    "%JDK_BIN%\javac.exe" -encoding UTF-8 -cp "lib\postgresql-42.7.4.jar" -d "out\classes" src\main\java\com\epilogue\Main.java src\main\java\com\epilogue\model\Models.java src\main\java\com\epilogue\db\DatabaseManager.java src\main\java\com\epilogue\ui\Theme.java src\main\java\com\epilogue\ui\PixelArtRenderer.java src\main\java\com\epilogue\ui\LoginFrame.java src\main\java\com\epilogue\ui\MainFrame.java
    echo [EPILOGUE] Uygulama baslatiliyor...
    "%JDK_BIN%\java.exe" -Dfile.encoding=UTF-8 -cp "out\classes;lib\postgresql-42.7.4.jar" com.epilogue.Main
) else (
    java -Dfile.encoding=UTF-8 -cp "out\classes;lib\postgresql-42.7.4.jar" com.epilogue.Main
)
pause
