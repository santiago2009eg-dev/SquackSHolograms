@echo off
echo Compilando SquackSHolograms (necesita Java 17 o superior y Maven)...
call mvn clean package
echo.
echo Listo: el .jar esta en la carpeta target\SquackSHolograms.jar
pause
