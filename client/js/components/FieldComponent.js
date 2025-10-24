/**
 * 場のカードコンポーネント
 * @module FieldComponent
 */

import { createCardElement } from './CardComponent.js';

/**
 * FieldComponent: 場のカードを表示
 * @param {string[]} cards - 場のカード配列
 * @param {string} message - 表示メッセージ
 * @param {string} containerId - 表示先コンテナID
 */
export function renderField(cards, message, containerId = 'fieldContainer') {
  const container = document.getElementById(containerId);
  if (!container) {
    console.warn(`コンテナ #${containerId} が見つかりません`);
    return;
  }

  // コンテナをクリア
  container.innerHTML = '';
  container.className = 'relative flex justify-center items-center w-full min-h-[250px] bg-green-800/50 rounded-3xl border-4 border-green-700 p-4';
  container.style.backgroundColor = 'rgba(22, 101, 52, 0.5)';
  container.style.borderColor = '#15803d';
  container.style.borderWidth = '4px';
  container.style.borderRadius = '1.5rem';

  if (cards && cards.length > 0) {
    // カードがある場合
    const cardsWrapper = document.createElement('div');
    cardsWrapper.className = 'flex';
    cardsWrapper.setAttribute('role', 'region');
    cardsWrapper.setAttribute('aria-label', '場のカード');
    
    cards.forEach((card, index) => {
      const cardWrapper = document.createElement('div');
      cardWrapper.className = index === 0 ? '' : '-ml-12';
      
      const cardElement = createCardElement(card, false, null);
      cardWrapper.appendChild(cardElement);
      cardsWrapper.appendChild(cardWrapper);
    });
    
    container.appendChild(cardsWrapper);
  } else {
    // カードがない場合はメッセージを表示
    const messageDiv = document.createElement('div');
    messageDiv.className = 'text-2xl font-semibold opacity-80';
    messageDiv.style.color = '#bbf7d0';
    messageDiv.textContent = message || '場は空です';
    messageDiv.setAttribute('role', 'status');
    messageDiv.setAttribute('aria-live', 'polite');
    container.appendChild(messageDiv);
  }
}
