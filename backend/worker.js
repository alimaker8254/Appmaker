const cors = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Methods": "POST, OPTIONS",
  "Access-Control-Allow-Headers": "Content-Type",
  "Content-Type": "application/json; charset=utf-8"
};

function reply(body, status = 200) {
  return new Response(JSON.stringify(body), { status, headers: cors });
}

export default {
  async fetch(request, env) {
    if (request.method === "OPTIONS") return new Response(null, { headers: cors });
    if (request.method !== "POST") return reply({ error: "Method not allowed" }, 405);

    // Configure a Cloudflare Rate Limiting binding named AI_LIMITER before deployment.
    if (!env.AI_LIMITER || !env.OPENAI_API_KEY) {
      return reply({ error: "Server is not configured yet." }, 503);
    }

    const ip = request.headers.get("CF-Connecting-IP") || "unknown";
    const { success } = await env.AI_LIMITER.limit({ key: ip });
    if (!success) return reply({ error: "درخواست‌های زیادی فرستاده شده؛ کمی بعد دوباره تلاش کن." }, 429);

    let body;
    try {
      body = await request.json();
    } catch {
      return reply({ error: "درخواست نامعتبر است." }, 400);
    }

    const action = body?.action;
    const topic = String(body?.topic || "").trim().slice(0, 120);
    const text = String(body?.text || "").trim();
    if (!["summarize", "flashcard"].includes(action)) return reply({ error: "عملیات نامعتبر است." }, 400);
    if (!text || text.length > 12000) return reply({ error: "متن باید بین ۱ تا ۱۲۰۰۰ نویسه باشد." }, 400);

    const task = action === "summarize"
      ? "متن را به فارسی روان و دقیق در چند نکته کوتاه خلاصه کن. فقط متن خلاصه را برگردان."
      : 'بر اساس متن، یک سؤال آموزشی و پاسخ کوتاه بساز. فقط یک JSON معتبر با کلیدهای "question" و "answer" برگردان و هیچ متن اضافه‌ای ننویس.';

    const upstream = await fetch("https://api.openai.com/v1/responses", {
      method: "POST",
      headers: {
        "Authorization": `Bearer ${env.OPENAI_API_KEY}`,
        "Content-Type": "application/json"
      },
      body: JSON.stringify({
        model: env.OPENAI_MODEL || "gpt-6.2-sol",
        instructions: "تو دستیار آموزشی اپ MindKeep هستی. فقط برای یادگیری و مرور درسی کمک کن. پاسخ‌ها فارسی، روشن، متناسب با سن دانش‌آموز و وفادار به متن منبع باشند. اگر متن کافی نیست، این را صادقانه بگو.",
        input: `موضوع: ${topic || "بدون عنوان"}\n\nوظیفه: ${task}\n\nمتن منبع:\n${text}`,
        max_output_tokens: 700
      })
    });

    const data = await upstream.json().catch(() => ({}));
    if (!upstream.ok) {
      return reply({ error: "سرویس هوش مصنوعی در دسترس نیست. تنظیمات سرور را بررسی کنید." }, 502);
    }
    const output = (data.output || [])
      .flatMap(item => item.content || [])
      .filter(item => item.type === "output_text")
      .map(item => item.text)
      .join("\n").trim();
    if (!output) return reply({ error: "پاسخ قابل خواندن دریافت نشد." }, 502);

    if (action === "flashcard") {
      try {
        const parsed = JSON.parse(output);
        if (!parsed.question || !parsed.answer) throw new Error("invalid");
        return reply({ question: String(parsed.question).slice(0, 500), answer: String(parsed.answer).slice(0, 1200) });
      } catch {
        return reply({ error: "ساخت سؤال و پاسخ ناموفق بود؛ دوباره تلاش کن." }, 502);
      }
    }
    return reply({ text: output.slice(0, 5000) });
  }
};
