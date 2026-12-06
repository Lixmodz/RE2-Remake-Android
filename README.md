# Local To-do

A small native Android task-list app with on-device persistence. Add tasks, mark them complete, filter All/Active/Done, delete individual tasks, or clear completed tasks. Data is stored locally as JSON in app-private `SharedPreferences`; it is not uploaded or synchronized.

## Build

```sh
gradle assembleDebug
```

The APK is at `app/build/outputs/apk/debug/app-debug.apk`.
