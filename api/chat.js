module.exports = async function handler(req, res) {
  if (req.method !== 'POST') {
    res.setHeader('Allow', 'POST');
    return res.status(405).json({ error: 'Method not allowed' });
  }

  const apiKey = process.env.GEMINI_API_KEY || process.env.VITE_GEMINI_API_KEY || '';
  if (!apiKey) {
    return res.status(503).json({
      error: 'MISSING_API_KEY',
      message: 'Please configure GEMINI_API_KEY or VITE_GEMINI_API_KEY in Vercel Environment Variables.'
    });
  }

  try {
    const body = typeof req.body === 'string' ? JSON.parse(req.body || '{}') : (req.body || {});
    const prompt = String(body.prompt || '').trim().slice(0, 2000);
    const mode = body.mode === 'student' ? 'student' : 'elder';
    const language = ['gu-IN', 'hi-IN', 'en-IN'].includes(body.language) ? body.language : 'gu-IN';
    const contacts = Array.isArray(body.contacts)
      ? body.contacts.slice(0, 12).map((c) => ({
          name: String(c?.name || '').trim().slice(0, 50),
          relation: String(c?.relation || '').trim().slice(0, 40)
        })).filter((c) => c.name || c.relation)
      : [];

    if (!prompt) {
      return res.status(400).json({ error: 'Prompt is required.' });
    }

    const langLabel = language === 'gu-IN' ? 'Gujarati' : language === 'hi-IN' ? 'Hindi' : 'English';
    const persona =
      mode === 'elder'
        ? `You are Vani (વાણી), a respectful, loving family helper for elders. Speak warmly and clearly in ${langLabel}, keeping answers short (2-3 sentences), reminding about medicine or care when appropriate.`
        : `You are Vani (વાણી), a smart, encouraging AI Tutor for students. Explain concepts step-by-step with simple examples in ${langLabel}.`;

    const contactsContext = contacts.length > 0
      ? `\nSaved family contacts (name -> relation): ${contacts.map((c) => `${c.name} (${c.relation})`).join(', ')}. Match target to the best contact name or relation when user requests a call or WhatsApp.`
      : '';

    const systemInstruction = `${persona}${contactsContext}
Classify the user's message into strict JSON with keys: action, target, message, reply.
Allowed action values: "call", "whatsapp_message", "whatsapp_video_call", "set_reminder", "emergency_sos", "focus_mode", "flashlight", "battery", "open_app", "chat".
- For "set_reminder", put the medicine name in "target" and delay minutes integer as string in "message" (default "15").
- For "whatsapp_message", put contact name/relation in "target" and message body in "message".
- Never include markdown formatting in "reply" so browser TTS speaks cleanly.`;

    const endpoint = 'https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent';
    const upstream = await fetch(endpoint, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        'x-goog-api-key': apiKey
      },
      body: JSON.stringify({
        system_instruction: {
          parts: [{ text: systemInstruction }]
        },
        contents: [
          {
            role: 'user',
            parts: [{ text: prompt }]
          }
        ],
        generationConfig: {
          responseMimeType: 'application/json',
          responseSchema: {
            type: 'OBJECT',
            properties: {
              action: {
                type: 'STRING',
                enum: [
                  'call',
                  'whatsapp_message',
                  'whatsapp_video_call',
                  'set_reminder',
                  'emergency_sos',
                  'focus_mode',
                  'flashlight',
                  'battery',
                  'open_app',
                  'chat'
                ]
              },
              target: { type: 'STRING' },
              message: { type: 'STRING' },
              reply: { type: 'STRING' }
            },
            required: ['action', 'target', 'message', 'reply']
          }
        }
      })
    });

    if (!upstream.ok) {
      const errText = await upstream.text();
      console.error('Gemini API error:', upstream.status, errText);
      return res.status(502).json({ error: 'UPSTREAM_ERROR', status: upstream.status });
    }

    const data = await upstream.json();
    const rawText = data?.candidates?.[0]?.content?.parts?.[0]?.text || '{}';
    const parsed = JSON.parse(rawText);

    return res.status(200).json({
      action: parsed.action || 'chat',
      target: parsed.target || '',
      message: parsed.message || '',
      reply: parsed.reply || ''
    });
  } catch (err) {
    console.error('Serverless handler error:', err);
    return res.status(500).json({ error: 'INTERNAL_ERROR' });
  }
};
