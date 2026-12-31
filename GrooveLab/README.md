# Groove Lab: Dance Teacher

Android dance-teacher app for ages 9 to 20, by Ishtah Software Solutions.
Package `com.ishtahsoft.groovelab`. Kotlin + Jetpack Compose, minSdk 26, targetSdk 36.

## How it teaches
1. **Teach me:** Coach Groove (phone text-to-speech) explains each count while the animated dancer
   holds that position, then runs the move slowly with the beat.
2. **Practise with the beat:** speed slider (60 to 140 BPM), beat styles (Pop, Hip-hop, Dhol), mirror mode.
3. **Practise with camera:** front camera + MediaPipe pose model (bundled in `assets/`, runs on the phone).
   Each count is compared with the move's target pose; body lines turn green/orange/red and the coach
   speaks tips like "Lift your left arm higher". Score and stars at the end.

Also: 16 original moves in 3 levels, 5 routines, Dance Dice (random 4-move mix), streaks and badges.

## Privacy / Play Families policy
- No ads, no accounts. Camera frames, songs and the profile (age, gender, country) never leave the phone.
- Anonymous usage events go to Ishtah's own collector in the shared "Ishtah Insights" format
  (`data/Analytics.kt`, endpoint https://apps.ishtahsoft.com/insights/api/events): `iid` is always null,
  a fresh random session id per launch, no AAID (AD_ID permission removed) or Android ID; toggle in Safety.
- All moves, routines and beats are original (beats are synthesised in `audio/BeatSynth.kt`).

## Code map
- `dance/` poses, moves, routines, timeline (pure Kotlin, unit-tested)
- `coach/` PoseCoach scoring and tips (pure Kotlin), PoseTracker (MediaPipe), Teacher (TTS)
- `audio/` beat synth and AudioTrack engine; the beat position drives the dancer so they stay in sync
- `ui/` Compose screens

## Build
The cloud dev container can't reach Google's Maven, so builds run in GitHub Actions
(`.github/workflows/groove-lab.yml`), which uploads the debug APK as an artifact.
