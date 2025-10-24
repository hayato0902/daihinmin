/**
 * 手札コンポーネント
 * @module HandComponent
 */

import { createCardElement } from './CardComponent.js';

/**
 * HandComponent: 手札全体を表示
 * @param {string[]} cards - 手札のカード配列
 * @param {string[]} selectedCards - 選択中のカード配列
 * @param {function} onCardClick - カードクリック時のコールバック
 * @param {string} containerId - 表示先コンテナID
 */
export function renderHand(cards, selectedCards, onCardClick, containerId = 'handContainer') {
  const container = document.getElementById(containerId);
  if (!container) {
    console.warn(`コンテナ #${containerId} が見つかりません`);
    return;
  }

  // コンテナをクリア
  container.innerHTML = '';
  container.className = 'flex justify-center items-end min-h-[140px] p-4';

  if (!cards || cards.length === 0) {
    const emptyMessage = document.createElement('div');
    emptyMessage.className = 'text-2xl opacity-60';
    emptyMessage.textContent = '手札がありません';
    container.appendChild(emptyMessage);
    return;
  }

  // 各カードを生成して追加
  cards.forEach((card, index) => {
    const isSelected = selectedCards.includes(card);
    const cardWrapper = document.createElement('div');
    cardWrapper.className = index === 0 ? '' : '-ml-12';
    
    const cardElement = createCardElement(card, isSelected, onCardClick);
    cardWrapper.appendChild(cardElement);
    container.appendChild(cardWrapper);
  });
}
