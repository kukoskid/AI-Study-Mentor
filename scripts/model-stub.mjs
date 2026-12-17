// Deterministic, loopback-only Ollama fixture. No user materials or external calls.
import { createServer } from 'node:http'
const topicName = 'SQL'
const server = createServer(async (req, res) => {
  let body = ''
  for await (const chunk of req) body += chunk
  const payload = JSON.parse(body)
  const send = (value) => {
    res.setHeader('Content-Type', 'application/json')
    res.end(JSON.stringify(value))
  }
  if (req.url === '/api/embed') {
    if (payload.input.some((text) => text.includes('MODEL_OFFLINE'))) {
      res.writeHead(503)
      res.end()
      return
    }
    return send({
      embeddings: payload.input.map(() => [1, ...Array(1023).fill(0)]),
    })
  }
  if (req.url !== '/api/chat') {
    res.writeHead(404)
    res.end()
    return
  }
  const fields = payload.format?.properties ?? {}
  const count = (body.match(/Which SQL command/g) ?? []).length
  const english =
    payload.messages[0].content.includes('in English.') ||
    payload.messages[0].content.includes('in English,') ||
    payload.messages[0].content.includes('in\nEnglish.')
  const result = fields.questions
    ? {
        questions: [
          {
            question: 'Which SQL command reads rows? (' + (count + 1) + ')',
            options: ['SELECT', 'DELETE', 'UPDATE', 'INSERT'],
            correctAnswerIndex: 0,
            explanation: 'SELECT reads rows.',
            topicName,
          },
        ],
      }
    : fields.tasks
      ? {
          title: english ? 'Your weekly plan' : 'План за учење',
          goal: english ? 'Master the basics' : 'Совладај ги основите',
          tasks: [
            {
              day: 1,
              topicName,
              activity: english ? 'Review your notes' : 'Прочитај ги белешките',
              durationMinutes: 20,
              expectedOutcome: english
                ? 'Explain the concepts'
                : 'Разбирање на поимите',
            },
          ],
        }
      : fields.weakConcepts
        ? {
            summary: english ? 'Review the commands' : 'Повтори ги наредбите',
            weakConcepts: [
              {
                concept: english ? 'Reading' : 'Читање',
                reason: english ? 'Incorrect command' : 'Погрешна наредба',
                priority: 'HIGH',
              },
            ],
            recommendations: [english ? 'Take another quiz' : 'Реши нов квиз'],
          }
        : fields.recommendations
          ? {
              summary: english ? 'Focus on reading' : 'Фокусирај се на читање',
              recommendations: [
                {
                  topicName,
                  priority: 'HIGH',
                  reason: english ? 'More practice needed' : 'Потребна е вежба',
                  suggestedAction: english
                    ? 'Review your notes'
                    : 'Прочитај ги белешките',
                },
              ],
            }
          : null
  send({
    message: {
      content: result
        ? JSON.stringify(result)
        : '**SQL** uses SELECT to read rows. <script>alert(1)</script>',
    },
  })
})
server.listen(0, '127.0.0.1', () => console.log(server.address().port))
