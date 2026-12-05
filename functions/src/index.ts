import * as functions from "firebase-functions";
import * as admin from "firebase-admin";
import { SpeechClient, protos } from "@google-cloud/speech";

admin.initializeApp();

const speechClient = new SpeechClient();

/**
 * Secure proxy for Google Cloud Speech-to-Text (Amharic am-ET).
 * - Requires Firebase App Check (enable in console)
 * - Never exposes credentials to the client
 * - Accepts base64 audio
 * - Returns Amharic transcript with confidence
 */
export const transcribeSpeech = functions
  .runWith({
    timeoutSeconds: 60,
    memory: "512MB",
  })
  .https.onCall(async (data, context) => {
    // Uncomment when App Check is enabled:
    // if (context.app === undefined) {
    //   throw new functions.https.HttpsError("failed-precondition", "App Check required");
    // }

    const languageCode: string = data.languageCode || "am-ET";
    const audioBase64: string | undefined = data.audioBase64;
    const enableAutomaticPunctuation: boolean =
      data.enableAutomaticPunctuation !== false;

    if (!audioBase64 || typeof audioBase64 !== "string") {
      throw new functions.https.HttpsError(
        "invalid-argument",
        "audioBase64 is required"
      );
    }

    if (audioBase64.length > 3_500_000) {
      throw new functions.https.HttpsError(
        "invalid-argument",
        "Audio too long (max ~2 minutes)"
      );
    }

    const request: protos.google.cloud.speech.v1.IRecognizeRequest = {
      audio: { content: audioBase64 },
      config: {
        encoding: "MP3",
        sampleRateHertz: 16000,
        languageCode,
        model: "latest_long",
        enableAutomaticPunctuation,
        enableWordConfidence: true,
      },
    };

    try {
      const [response] = await speechClient.recognize(request);
      const results = response.results || [];

      if (results.length === 0) {
        return { transcript: "", confidence: 0, languageCode };
      }

      const alternative = results[0].alternatives?.[0];
      const transcript = alternative?.transcript || "";
      const confidence = alternative?.confidence ?? 0;

      return {
        transcript: transcript.trim(),
        confidence,
        languageCode,
        words: alternative?.words?.map((w) => ({
          word: w.word,
          confidence: w.confidence,
        })),
      };
    } catch (err: any) {
      console.error("Speech recognition failed", err);
      throw new functions.https.HttpsError(
        "internal",
        "Speech recognition failed: " + (err.message || "unknown")
      );
    }
  });
