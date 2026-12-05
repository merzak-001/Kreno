Set fso = CreateObject("Scripting.FileSystemObject")
Set shell = CreateObject("WScript.Shell")
appDir = fso.GetParentFolderName(WScript.ScriptFullName)

' Check if port 2000 is already responding
Function IsServerUp()
  On Error Resume Next
  Set http = CreateObject("MSXML2.ServerXMLHTTP.6.0")
  http.setTimeouts 500, 500, 500, 500
  http.open "GET", "http://127.0.0.1:2000", False
  http.send
  If Err.Number = 0 And http.status >= 200 And http.status < 500 Then
    IsServerUp = True
  Else
    IsServerUp = False
  End If
  On Error GoTo 0
End Function

If Not IsServerUp() Then
  shell.CurrentDirectory = appDir
  shell.Run "cmd.exe /c npx next start -H 127.0.0.1 -p 2000", 0, False
End If
