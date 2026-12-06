import * as functions from "firebase-functions";
import * as admin from "firebase-admin";
import { SpeechClient, protos } from "@google-cloud/speech";

admin.initializeApp();

const speechClient = new SpeechClient();

/**
 * Secure proxy for Google Cloud Speech-to-Text (Amharic am-ET).
 * Accepts base64 audio from the Android IME (AAC in M4A).
 * Never exposes credentials to the client.
 */
export const transcribeSpeech = functions
  .runWith({
    timeoutSeconds: 60,
    memory: "512MB",
  })
  .https.onCall(async (data, context) => {
    // Production: require App Check
    // if (context.app === undefined) {
    //   throw new functions.https.HttpsError("failed-precondition", "App Check required");
    // }

    const languageCode: string = data?.languageCode || "am-ET";
    const audioBase64: string | undefined = data?.audioBase64;
    const enableAutomaticPunctuation: boolean =
      data?.enableAutomaticPunctuation !== false;

    if (!audioBase64 || typeof audioBase64 !== "string") {
      throw new functions.https.HttpsError(
        "invalid-argument",
        "audioBase64 is required"
      );
    }

    if (audioBase64.length > 4_000_000) {
      throw new functions.https.HttpsError(
        "invalid-argument",
        "Audio too long (max ~2 minutes)"
      );
    }

    const request: protos.google.cloud.speech.v1.IRecognizeRequest = {
      audio: { content: audioBase64 },
      config: {
        encoding: "ENCODING_UNSPECIFIED" as any,
        sampleRateHertz: 16000,
        languageCode,
        alternativeLanguageCodes: languageCode === "am-ET" ? ["en-US"] : [],
        model: "latest_long",
        enableAutomaticPunctuation,
        enableWordConfidence: true,
        audioChannelCount: 1,
      },
    };

    try {
      const [response] = await speechClient.recognize(request);
      const results = response.results || [];

      if (results.length === 0) {
        return { transcript: "", confidence: 0, languageCode };
      }

      let transcript = "";
      let confidenceSum = 0;
      let confidenceCount = 0;

      for (const result of results) {
        const alt = result.alternatives?.[0];
        if (alt?.transcript) {
          transcript += (transcript ? " " : "") + alt.transcript.trim();
          if (typeof alt.confidence === "number") {
            confidenceSum += alt.confidence;
            confidenceCount++;
          }
        }
      }

      const confidence =
        confidenceCount > 0 ? confidenceSum / confidenceCount : 0;

      return {
        transcript: transcript.trim(),
        confidence,
        languageCode,
      };
    } catch (err: any) {
      console.error("Speech recognition failed", err);
      throw new functions.https.HttpsError(
        "internal",
        "Speech recognition failed: " + (err.message || "unknown")
      );
    }
  });
