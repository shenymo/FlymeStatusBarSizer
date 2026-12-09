const encoder = new TextEncoder();

export default {
    async fetch(request, env) {
        const supplied = encoder.encode(request.headers.get("Authorization") ?? "");
        const expected = encoder.encode(`Bearer ${env.UPLOAD_TOKEN}`);
        if (!env.UPLOAD_TOKEN || supplied.length !== expected.length
                || !crypto.subtle.timingSafeEqual(supplied, expected)) {
            return new Response(null, { status: 401 });
        }

        const url = new URL(request.url);
        if (!/^\/\d{4}-\d{2}-\d{2}\.sqlite3\.gz$/.test(url.pathname)) {
            return new Response(null, { status: 404 });
        }

        const key = `daily${url.pathname}`;
        const uploadId = url.searchParams.get("uploadId");
        if (request.method === "POST" && !uploadId) {
            if (await env.BACKUPS.head(key)) {
                return Response.json({ exists: true });
            }
            const upload = await env.BACKUPS.createMultipartUpload(key, {
                httpMetadata: { contentType: "application/gzip" },
            });
            return Response.json({ uploadId: upload.uploadId });
        }

        if (!uploadId) {
            return new Response(null, { status: 400 });
        }
        const upload = env.BACKUPS.resumeMultipartUpload(key, uploadId);
        switch (request.method) {
            case "PUT": {
                const partNumber = Number(url.searchParams.get("partNumber"));
                const size = Number(request.headers.get("Content-Length"));
                if (!Number.isInteger(partNumber) || partNumber < 1 || partNumber > 10000
                        || !Number.isInteger(size) || size < 1 || size > 16 * 1024 * 1024) {
                    return new Response(null, { status: 400 });
                }
                return Response.json(await upload.uploadPart(partNumber, await request.arrayBuffer()));
            }
            case "POST": {
                const object = await upload.complete(await request.json());
                return Response.json({ key: object.key, size: object.size });
            }
            case "DELETE":
                await upload.abort();
                return new Response(null, { status: 204 });
            default:
                return new Response(null, { status: 405 });
        }
    },
};
