package com.steadings.landmark;

/** An enabled landmark together with the bytes of its template, as both were when the snapshot was taken. */
public record LoadedLandmark(Landmark landmark, byte[] template) {
    public LoadedLandmark {
        template = template.clone();
    }

    @Override
    public byte[] template() {
        return template.clone();
    }
}
