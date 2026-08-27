import { useEffect, useRef } from 'react'
import { Client } from '@stomp/stompjs'
import SockJS from 'sockjs-client'
import { useAuth } from '../context/AuthContext'

/**
 * Subscribes to tenant-scoped STOMP topics and invokes callbacks on push events.
 * Auth uses JWT query param; subscription is restricted to the caller's tenant on the server.
 */
export function useTenantRealtime({ onStudentEvent, onCourseEvent } = {}) {
  const { user, accessToken } = useAuth()
  const studentCb = useRef(onStudentEvent)
  const courseCb = useRef(onCourseEvent)
  studentCb.current = onStudentEvent
  courseCb.current = onCourseEvent

  useEffect(() => {
    if (!user?.tenantId || !accessToken) {
      return undefined
    }

    const client = new Client({
      webSocketFactory: () => new SockJS(`/ws?access_token=${encodeURIComponent(accessToken)}`),
      reconnectDelay: 4000,
      heartbeatIncoming: 10000,
      heartbeatOutgoing: 10000,
      onConnect: () => {
        const tenant = user.tenantId
        client.subscribe(`/topic/tenant.${tenant}.students`, (message) => {
          try {
            const payload = JSON.parse(message.body)
            studentCb.current?.(payload)
          } catch {
            // ignore malformed payloads
          }
        })
        client.subscribe(`/topic/tenant.${tenant}.courses`, (message) => {
          try {
            const payload = JSON.parse(message.body)
            courseCb.current?.(payload)
          } catch {
            // ignore malformed payloads
          }
        })
      },
      onStompError: (frame) => {
        console.warn('STOMP error', frame.headers['message'] || frame.body)
      },
      onWebSocketError: () => {
        console.warn('WebSocket connection error')
      }
    })

    client.activate()
    return () => {
      client.deactivate()
    }
  }, [user?.tenantId, accessToken])
}
