@echo off
cd /d C:\Users\Mega-PC\AppData\Local\Temp\mawalni-ml-service
C:\Users\Mega-PC\AppData\Local\Programs\Python\Python313\python.exe -m uvicorn main:app --host 0.0.0.0 --port 8000
