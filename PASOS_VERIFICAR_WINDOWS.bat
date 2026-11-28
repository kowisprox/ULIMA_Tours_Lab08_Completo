@echo off
chcp 65001 >nul
setlocal
where mvn >nul 2>nul
if errorlevel 1 (
 echo ERROR: Maven no está instalado o no está en PATH. Instalar Maven 3.9+ y JDK 17+.
 exit /b 1
)
echo === 1. Suite ordinaria + JaCoCo ===
call mvn clean test
if errorlevel 1 (
 echo ERROR: Falta revisar los test antes de PIT. Consulte target\surefire-reports.
 exit /b 1
)
echo JaCoCo: target\site\jacoco\index.html
echo === 2. PIT: CalculadoraPrecio ===
call mvn test-compile org.pitest:pitest-maven:mutationCoverage -Dpit.clases=pe.edu.ulima.is2.viajes.servicio.CalculadoraPrecio
if errorlevel 1 exit /b 1
echo Guardar ahora captura PIT de CalculadoraPrecio; la siguiente ejecución sobreescribe el reporte.
pause
echo === 3. PIT: paquete reportes ===
call mvn test-compile org.pitest:pitest-maven:mutationCoverage -Dpit.clases=pe.edu.ulima.is2.viajes.reportes.*
if errorlevel 1 exit /b 1
echo Guardar ahora captura PIT de reportes.
pause
echo === 4. PIT: toda la aplicación ===
call mvn test-compile org.pitest:pitest-maven:mutationCoverage
if errorlevel 1 exit /b 1
echo Reporte PIT global: target\pit-reports\index.html
echo FIN. Capturar resultados y completar informe.
