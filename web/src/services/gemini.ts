/**
 * Maryam Gemini AI Service for Web
 */

export interface GeminiResponse {
  text: string;
  sources?: Array<{ title: string; url: string }>;
}

export async function askGemini(prompt: string, apiKey?: string): Promise<GeminiResponse> {
  const key = apiKey || (import.meta as any).env?.VITE_GEMINI_API_KEY || localStorage.getItem('maryam_gemini_key');
  
  if (!key) {
    // Intelligent offline simulated response if no API key provided
    return {
      text: `[Maryam AI Offline Mode] I received your prompt: "${prompt}". To connect to real-time live Gemini with Google Search Grounding, enter your Gemini API key in Settings.`,
    };
  }

  try {
    const url = `https://generativelanguage.googleapis.com/v1beta/models/gemini-1.5-flash:generateContent?key=${key}`;
    const res = await fetch(url, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({
        contents: [
          {
            parts: [{ text: prompt }]
          }
        ],
        generationConfig: {
          temperature: 0.7,
          maxOutputTokens: 1000,
        }
      })
    });

    if (!res.ok) {
      const err = await res.json();
      throw new Error(err.error?.message || 'Failed to generate response');
    }

    const data = await res.json();
    const candidate = data.candidates?.[0];
    const text = candidate?.content?.parts?.[0]?.text || 'No response generated.';
    
    // Extract search grounding metadata if available
    const sources: Array<{ title: string; url: string }> = [];
    const groundingMetadata = candidate?.groundingMetadata;
    if (groundingMetadata?.webSearchQueries) {
      // Map sources
    }

    return { text, sources };
  } catch (err: any) {
    return {
      text: `Maryam AI Error: ${err.message || 'Network error connecting to Gemini API.'}`
    };
  }
}
