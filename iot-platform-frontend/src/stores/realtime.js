import { defineStore } from 'pinia'
import SockJS from 'sockjs-client'
import { Client } from '@stomp/stompjs'

function wsBaseUrl() {
  const configured = import.meta.env.VITE_WS_URL
  if (configured) return configured
  return `${window.location.origin}/ws`
}

export const useRealtimeStore = defineStore('realtime', {
  state: () => ({
    connected: false,
    lastTelemetry: null,
    lastShadow: null,
    lastAlert: null,
    lastCommand: null,
    lastDashboard: null,
    lastDevice: null,
    client: null,
  }),
  actions: {
    connect() {
      if (this.client?.active) return
      const client = new Client({
        webSocketFactory: () => new SockJS(wsBaseUrl()),
        reconnectDelay: 5000,
        onConnect: () => {
          this.connected = true
          const bind = (topic, key) => {
            client.subscribe(topic, (message) => {
              try {
                this[key] = JSON.parse(message.body)
              } catch {
                this[key] = message.body
              }
            })
          }
          bind('/topic/telemetry', 'lastTelemetry')
          bind('/topic/shadow', 'lastShadow')
          bind('/topic/alerts', 'lastAlert')
          bind('/topic/commands', 'lastCommand')
          bind('/topic/dashboard', 'lastDashboard')
          bind('/topic/devices', 'lastDevice')
        },
        onDisconnect: () => {
          this.connected = false
        },
        onStompError: () => {
          this.connected = false
        },
      })
      this.client = client
      client.activate()
    },
    disconnect() {
      if (this.client) {
        this.client.deactivate()
        this.client = null
      }
      this.connected = false
    },
  },
})
