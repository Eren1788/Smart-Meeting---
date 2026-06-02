/**
 * WebSocket 多终端连接管理
 * 支持断线重连、心跳检测
 */

let ws = null
let heartbeatTimer = null
let reconnectTimer = null
let reconnectAttempts = 0
const MAX_RECONNECT_ATTEMPTS = 10
const HEARTBEAT_INTERVAL = 30000
const RECONNECT_INTERVAL = 5000

const listeners = new Map()

/**
 * 初始化 WebSocket 连接
 */
export function initWebSocket(userId) {
  if (!userId) return
  if (ws && ws.readyState === WebSocket.OPEN) return

  const protocol = window.location.protocol === 'https:' ? 'wss:' : 'ws:'
  const host = window.location.host
  const url = `${protocol}//${host}/ws/notice/${userId}`

  ws = new WebSocket(url)

  ws.onopen = () => {
    console.log('[WS] 连接已建立')
    reconnectAttempts = 0
    startHeartbeat()
  }

  ws.onmessage = (event) => {
    try {
      const data = JSON.parse(event.data)
      // 触发对应类型的监听器
      const typeListeners = listeners.get(data.type) || []
      typeListeners.forEach(fn => fn(data))
      // 触发全局监听器
      const globalListeners = listeners.get('*') || []
      globalListeners.forEach(fn => fn(data))
    } catch (e) {
      console.warn('[WS] 消息解析失败:', e)
    }
  }

  ws.onclose = () => {
    console.log('[WS] 连接已关闭')
    stopHeartbeat()
    scheduleReconnect(userId)
  }

  ws.onerror = (error) => {
    console.error('[WS] 连接错误:', error)
    ws?.close()
  }
}

/**
 * 添加消息监听
 */
export function onWsMessage(type, callback) {
  if (!listeners.has(type)) {
    listeners.set(type, [])
  }
  listeners.get(type).push(callback)

  // 返回取消监听函数
  return () => {
    const arr = listeners.get(type)
    if (arr) {
      const idx = arr.indexOf(callback)
      if (idx > -1) arr.splice(idx, 1)
    }
  }
}

/**
 * 关闭 WebSocket 连接
 */
export function closeWebSocket() {
  stopHeartbeat()
  clearTimeout(reconnectTimer)
  ws?.close()
  ws = null
}

/**
 * 心跳检测
 */
function startHeartbeat() {
  stopHeartbeat()
  heartbeatTimer = setInterval(() => {
    if (ws?.readyState === WebSocket.OPEN) {
      ws.send(JSON.stringify({ type: 'heartbeat' }))
    }
  }, HEARTBEAT_INTERVAL)
}

function stopHeartbeat() {
  if (heartbeatTimer) {
    clearInterval(heartbeatTimer)
    heartbeatTimer = null
  }
}

/**
 * 断线重连
 */
function scheduleReconnect(userId) {
  if (reconnectAttempts >= MAX_RECONNECT_ATTEMPTS) {
    console.warn('[WS] 已达最大重连次数')
    return
  }
  reconnectAttempts++
  console.log(`[WS] 尝试第 ${reconnectAttempts} 次重连...`)
  clearTimeout(reconnectTimer)
  reconnectTimer = setTimeout(() => {
    initWebSocket(userId)
  }, RECONNECT_INTERVAL)
}
