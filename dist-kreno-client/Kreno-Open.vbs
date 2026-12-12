Set fso = CreateObject("Scripting.FileSystemObject")
Set shell = CreateObject("WScript.Shell")
baseDir = fso.GetParentFolderName(WScript.ScriptFullName)

shell.Run "wscript.exe """ & baseDir & "\Kreno-Server.vbs""", 0, True

Function IsServerUp()
  IsServerUp = False
  On Error Resume Next
  Set http = CreateObject("MSXML2.ServerXMLHTTP.6.0")
  http.setTimeouts 600, 600, 600, 600
  http.open "GET", "http://127.0.0.1:2000", False
  http.send
  If Err.Number = 0 Then
    Dim st
    st = http.status
    If Err.Number = 0 Then
      If st >= 200 And st < 500 Then
        IsServerUp = True
      End If
    End If
  End If
  On Error GoTo 0
End Function

For i = 1 To 20
  If IsServerUp() Then Exit For
  WScript.Sleep 500
Next

url = "http://127.0.0.1:2000"
edge1 = shell.ExpandEnvironmentStrings("%ProgramFiles(x86)%\Microsoft\Edge\Application\msedge.exe")
edge2 = shell.ExpandEnvironmentStrings("%ProgramFiles%\Microsoft\Edge\Application\msedge.exe")
chrome1 = shell.ExpandEnvironmentStrings("%ProgramFiles%\Google\Chrome\Application\chrome.exe")
chrome2 = shell.ExpandEnvironmentStrings("%ProgramFiles(x86)%\Google\Chrome\Application\chrome.exe")

If fso.FileExists(edge1) Then
  shell.Run """" & edge1 & """ --app=" & url, 1, False
ElseIf fso.FileExists(edge2) Then
  shell.Run """" & edge2 & """ --app=" & url, 1, False
ElseIf fso.FileExists(chrome1) Then
  shell.Run """" & chrome1 & """ --app=" & url, 1, False
ElseIf fso.FileExists(chrome2) Then
  shell.Run """" & chrome2 & """ --app=" & url, 1, False
Else
  shell.Run url, 1, False
End If
