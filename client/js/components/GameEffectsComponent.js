/**
 * ゲーム効果表示コンポーネント
 * @module GameEffectsComponent
 */

import { SPECIAL_EFFECTS } from '../utils/index.js';

/**
 * ゲーム効果表示
 * @param {Object} gameStatus - ゲーム状態 {revolution, jback, sequence}
 * @param {string} containerId - 表示先コンテナID
 */
export function renderGameEffects(gameStatus, containerId = 'gameEffectsContainer') {
  const container = document.getElementById(containerId);
  if (!container) {
    console.warn(`コンテナ #${containerId} が見つかりません`);
    return;
  }

  container.innerHTML = '';
  
  // 効果が何もない場合は非表示
  if (!gameStatus.revolution && !gameStatus.jback && !gameStatus.sequence) {
    container.style.display = 'none';
    return;
  }

  container.style.display = 'flex';
  container.style.cssText = 'display: flex; justify-content: center; gap: 1rem; flex-wrap: wrap; margin-bottom: 20px;';
  container.setAttribute('role', 'status');
  container.setAttribute('aria-live', 'polite');
  container.setAttribute('aria-label', 'ゲーム効果');

  // 革命
  if (gameStatus.revolution) {
    const revDiv = createEffectBadge(
      '🔥 革命発動中！',
      'linear-gradient(135deg, #ff0000, #ff6b6b)',
      true
    );
    container.appendChild(revDiv);
  }

  // Jバック
  if (gameStatus.jback) {
    const jbackDiv = createEffectBadge(
      '🃏 Jバック発動中！',
      'linear-gradient(135deg, #0066ff, #6bb6ff)',
      false
    );
    container.appendChild(jbackDiv);
  }

  // 階段
  if (gameStatus.sequence) {
    const seqDiv = createEffectBadge(
      '📶 階段発動中！',
      'linear-gradient(135deg, #00aa00, #66ff66)',
      false
    );
    container.appendChild(seqDiv);
  }
}

/**
 * 効果バッジを作成
 * @param {string} text - 表示テキスト
 * @param {string} gradient - グラデーション
 * @param {boolean} animate - アニメーションするか
 * @returns {HTMLElement}
 */
function createEffectBadge(text, gradient, animate) {
  const div = document.createElement('div');
  div.className = animate ? 'game-effect-badge' : '';
  div.style.cssText = `
    background: ${gradient};
    color: white;
    padding: 0.5rem 1rem;
    border-radius: 0.5rem;
    font-weight: bold;
    font-size: 1rem;
    box-shadow: 0 4px 6px rgba(0, 0, 0, 0.3);
  `;
  div.textContent = text;
  return div;
}
