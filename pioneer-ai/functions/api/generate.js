export async function onRequestPost({ request, env }) {
  const cors = {
    "Access-Control-Allow-Origin": "*",
    "Access-Control-Allow-Methods": "POST, OPTIONS",
    "Access-Control-Allow-Headers": "Content-Type",
  };

  try {
    const body = await request.json();
    const prompt = String(body.prompt || "").trim();
    const style = String(body.style || "photorealistic").trim();

    if (!prompt) {
      return Response.json({ error: "لطفاً توضیح تصویر را وارد کن." }, { status: 400, headers: cors });
    }
    if (prompt.length > 1800) {
      return Response.json({ error: "متن توضیح تصویر بیش از حد طولانی است." }, { status: 400, headers: cors });
    }
    if (!env.AI) {
      return Response.json({ error: "اتصال Workers AI هنوز در تنظیمات Cloudflare فعال نشده است." }, { status: 503, headers: cors });
    }

    const result = await env.AI.run("@cf/black-forest-labs/flux-1-schnell", {
      prompt: style + ", " + prompt,
      steps: 4
    });

    return Response.json({ image: "data:image/jpeg;charset=utf-8;base64," + result.image }, {
      headers: { ...cors, "Cache-Control": "no-store" }
    });
  } catch (error) {
    return Response.json({ error: "ساخت تصویر انجام نشد. کمی بعد دوباره امتحان کن." }, {
      status: 500,
      headers: cors
    });
  }
}

export async function onRequestOptions() {
  return new Response(null, {
    headers: {
      "Access-Control-Allow-Origin": "*",
      "Access-Control-Allow-Methods": "POST, OPTIONS",
      "Access-Control-Allow-Headers": "Content-Type"
    }
  });
}
