// Optional. Uses only the loopback Ollama API and synthetic input.
import assert from 'node:assert/strict'
async function call(endpoint, body) {
  const r = await fetch('http://127.0.0.1:11434/api/' + endpoint, {
    method: 'POST',
    headers: { 'content-type': 'application/json' },
    body: JSON.stringify({ ...body, stream: false }),
    signal: AbortSignal.timeout(120000),
  })
  if (!r.ok) throw Error('Ollama HTTP ' + r.status)
  return r.json()
}
const context =
  'The laboratory course uses blue folders and meets at 14:25 on Wednesday.'
const question = 'When does the laboratory course meet?'
const { embeddings } = await call('embed', {
  model: 'bge-m3',
  input: [context, question],
})
assert.deepEqual(
  embeddings.map((v) => v.length),
  [1024, 1024],
)
const similarity = embeddings[0].reduce(
  (s, v, i) => s + v * embeddings[1][i],
  0,
)
assert.ok(similarity >= 0.4)
const { message } = await call('chat', {
  model: 'qwen2.5:7b',
  messages: [
    { role: 'system', content: 'Answer only from this excerpt: ' + context },
    { role: 'user', content: question },
  ],
  options: { temperature: 0, num_predict: 80 },
})
assert.match(message.content, /Wednesday/i)
assert.match(message.content, /14:25|2:25/)
console.log({ similarity, answer: message.content })
