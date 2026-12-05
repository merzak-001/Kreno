Set fso = CreateObject("Scripting.FileSystemObject")
Set shell = CreateObject("WScript.Shell")
appDir = fso.GetParentFolderName(WScript.ScriptFullName)

' Ensure background server is running
shell.Run "wscript.exe """ & appDir & "\Kreno-Server.vbs""", 0, True

' Wait up to 15 seconds for Next.js production server to listen
Function IsServerUp()
  IsServerUp = False
  On Error Resume Next
  Set http = CreateObject("MSXML2.ServerXMLHTTP.6.0")
  http.setTimeouts 800, 800, 800, 800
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
  WScript.Sleep 750
Next

' Open in standalone app window (Edge or Chrome), fallback to default browser
url = "http://127.0.0.1:2000"
edgePath1 = shell.ExpandEnvironmentStrings("%ProgramFiles(x86)%\Microsoft\Edge\Application\msedge.exe")
edgePath2 = shell.ExpandEnvironmentStrings("%ProgramFiles%\Microsoft\Edge\Application\msedge.exe")
chromePath1 = shell.ExpandEnvironmentStrings("%ProgramFiles%\Google\Chrome\Application\chrome.exe")
chromePath2 = shell.ExpandEnvironmentStrings("%ProgramFiles(x86)%\Google\Chrome\Application\chrome.exe")

If fso.FileExists(edgePath1) Then
  shell.Run """" & edgePath1 & """ --app=" & url, 1, False
ElseIf fso.FileExists(edgePath2) Then
  shell.Run """" & edgePath2 & """ --app=" & url, 1, False
ElseIf fso.FileExists(chromePath1) Then
  shell.Run """" & chromePath1 & """ --app=" & url, 1, False
ElseIf fso.FileExists(chromePath2) Then
  shell.Run """" & chromePath2 & """ --app=" & url, 1, False
Else
  shell.Run url, 1, False
End If
