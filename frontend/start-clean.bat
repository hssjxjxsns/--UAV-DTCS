@echo off
echo 正在清理缓存...
set PATH=D:\javadownload\node;%PATH%
if exist node_modules\.vite rmdir /s /q node_modules\.vite
echo 缓存已清理
echo.
echo 正在启动开发服务器...
npm run dev
pause
