/**
 * アプリケーション設定
 * @module config
 */

/**
 * アプリケーション設定オブジェクト
 */
export const CONFIG = {
  // WebSocket設定
  WS_PROTOCOL: window.location.protocol === 'https:' ? 'wss:' : 'ws:',
  WS_HOST: window.location.hostname,
  WS_PORT: '8080',
  
  // ゲーム設定
  DEFAULT_SEATS: 4,
  DEFAULT_RULESET: 'MVP',
  
  // UI設定
  LOG_MAX_ENTRIES: 100,
  AUTO_SCROLL_LOG: true,
  
  // デバッグ設定
  DEBUG_MODE: true,
  ENABLE_CONSOLE_LOG: true,
};

/**
 * WebSocket URLを生成
 * @returns {string} WebSocket接続URL
 */
export function getWebSocketUrl() {
  return `${CONFIG.WS_PROTOCOL}//${CONFIG.WS_HOST}:${CONFIG.WS_PORT}/ws`;
}
