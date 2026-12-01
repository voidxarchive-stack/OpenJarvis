# Jarvis Live architecture (Android)

## Runtime boundaries

Compose UI
  -> Settings / System Access
  -> Live workspace
  -> Chat
  -> AssistantActionRouter (strict JSON schema + allowlist)
       -> AndroidSystemAccess (overlay / settings / launcher intents)
       -> JarvisAccessibilityService (global navigation only)
  -> AssistantOverlayService (user-started foreground service)
       -> WindowManager TYPE_APPLICATION_OVERLAY

## Modules in this phase

| Module | Responsibility | Current scope |
|---|---|---|
| AndroidSystemAccess.kt | Open OS permission pages; query overlay and accessibility state; launch allowlisted packages | Implemented |
| AssistantOverlayService.kt | Ongoing foreground notification and draggable compact overlay | Implemented; no microphone capture |
| JarvisAccessibilityService.kt | Explicit Back, Home, Recents, Notifications and Quick Settings actions | Implemented; does not inspect window content |
| AssistantActionRouter.kt | Parse constrained JSON and route allowlisted app/search/system actions | Implemented foundation |
| LiveScreenCaptureService.kt | Existing MediaProjection session and screen-share status panel | Existing implementation retained |

## Permission onboarding

1. The user opens Settings -> System Access.
2. Display over other apps settings opens Android's ACTION_MANAGE_OVERLAY_PERMISSION page. The user enables Jarvis manually.
3. Accessibility settings opens Android's system Accessibility page. The user must find and enable Jarvis system actions manually.
4. Start floating Jarvis starts the foreground service only after overlay permission is granted. The ongoing notification includes a Stop action.
5. Microphone permission remains a separate runtime permission requested by the existing voice/wake-word flow. Starting the floating panel does not start microphone capture.

## Action contract

The router accepts only JSON objects with one of these forms:

- {"type":"open_app","package":"com.instagram.android"}
- {"type":"search_youtube","query":"..."}
- {"type":"search_spotify","query":"..."}
- {"type":"system_back"}, {"type":"system_home"}, {"type":"system_recents"}, {"type":"system_notifications"}, {"type":"system_quick_settings"}

Unknown actions, arbitrary package names, blank searches and unrecognized JSON are rejected. The model is not allowed to supply arbitrary component names, shell commands, URLs or code. The Accessibility bridge is only active when the user has enabled it in Android settings.

## Android platform constraints

- The overlay is a compact touchable window. FLAG_NOT_TOUCH_MODAL allows touches outside its window bounds to reach the underlying app; it does not make the overlay itself click-through.
- The service uses the Android 14+ specialUse foreground-service type with a declared subtype and a persistent notification. Distribution policy and target-SDK requirements must be reviewed before release.
- Microphone capture in the background has additional Android 14+ while-in-use and foreground-service restrictions. It must be started from a visible, user-initiated flow with RECORD_AUDIO granted and a microphone foreground-service type.
- Accessibility must never be enabled programmatically. This implementation does not read screen text, passwords, messages or keystrokes.
- YouTube and Spotify deep links open their search surfaces. Third-party apps control whether playback can begin automatically; Jarvis does not promise silent or unattended playback.
- Global media-session control requires a separate, user-granted Notification Listener integration and active-session handling. It is not enabled in this phase.

## Next engineering phases

1. Add a dedicated microphone foreground service and AudioRecord engine with explicit start/stop, AudioFocus, sample-rate negotiation and bounded buffers.
2. Add a partial-result STT adapter (Android SpeechRecognizer first; optional remote streaming STT adapter later) and lifecycle-safe caption events.
3. Add a 60 Hz waveform renderer driven by amplitude/RMS samples; keep rendering separate from the capture thread.
4. Add streaming LLM response events and chunked TTS with cancellation, duck/restore AudioFocus and interruption handling.
5. Add a media-session bridge only after a separate notification-listener consent flow; keep playback controls behind user-visible confirmation.
6. Add instrumentation tests on real Android 14/15/16 devices, including OEM background restrictions, overlay drag/touch behavior and permission revocation.

## Validation checklist

- [ ] Build and unit tests pass on CI.
- [ ] Overlay can be started and stopped from Settings.
- [ ] Overlay remains visible while switching apps and is removed on Stop.
- [ ] Touches outside overlay bounds continue to reach the underlying app.
- [ ] Accessibility service is disabled by default and only works after manual enablement.
- [ ] Global actions fail closed when Accessibility is disabled.
- [ ] App launch and search actions reject unapproved packages and malformed JSON.
- [ ] Microphone, transcription, waveform and TTS phases are tested independently before being described as live.
