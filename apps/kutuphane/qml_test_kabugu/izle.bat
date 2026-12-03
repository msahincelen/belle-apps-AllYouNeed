@echo off
rem VM'de bir kez calistir (simge durumuna al). PC'deki ekran_test.py istek.txt yazinca sahneleri acar.
title qtest izleyici
:dongu
ping -n 2 127.0.0.1 >nul
if not exist Z:\qtest\istek.txt goto dongu
set /p U=<Z:\qtest\istek.txt
del Z:\qtest\istek.txt
echo %TIME% istek: %U%
call Z:\qtest\calistir_%U%.bat
echo %TIME% bitti: %U%
goto dongu
