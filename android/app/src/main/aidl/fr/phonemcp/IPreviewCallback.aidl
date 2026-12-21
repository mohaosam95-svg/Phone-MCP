package fr.phonemcp;
oneway interface IPreviewCallback {
    void onSessionsChanged(String state);
    void onLiveFrame(String sessionId, String packageName, in byte[] jpeg, long capturedAtNanos, long sequence);
}
