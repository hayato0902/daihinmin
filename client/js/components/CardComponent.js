/**
 * カードコンポーネント
 * @module CardComponent
 */

import { parseCard, isRedCard, getSuitSymbol } from '../utils/index.js';

/**
 * CardComponent: カード1枚を表示するHTML要素を生成
 * @param {string} card - カード文字列 (例: "7H")
 * @param {boolean} isSelected - 選択状態
 * @param {function|null} onCardClick - クリック時のコールバック
 * @returns {HTMLElement} カード要素
 */
export function createCardElement(card, isSelected, onCardClick = null) {
  const { rank, suit } = parseCard(card);
  const isRed = isRedCard(suit);
  const colorClass = isRed ? 'text-red-500' : 'text-black';
  const suitSymbol = getSuitSymbol(suit);

  const cardDiv = document.createElement('div');
  cardDiv.className = `relative w-20 h-28 bg-white border border-gray-300 rounded-lg shadow-md cursor-pointer transition-transform duration-200 ease-in-out ${
    isSelected ? 'transform -translate-y-4 shadow-lg ring-2 ring-yellow-400' : 'hover:-translate-y-2'
  }`;
  
  // アクセシビリティ属性
  cardDiv.setAttribute('role', 'button');
  cardDiv.setAttribute('aria-label', `カード ${rank} ${suitSymbol}`);
  cardDiv.setAttribute('tabindex', onCardClick ? '0' : '-1');
  
  cardDiv.innerHTML = `
    <div class="absolute top-1 left-2 text-2xl font-bold ${colorClass}">
      <span>${rank}</span>
    </div>
    <div class="absolute inset-0 flex items-center justify-center text-5xl ${colorClass} opacity-60">
      <span>${suitSymbol}</span>
    </div>
    <div class="absolute bottom-2.5 left-2 text-xl ${colorClass}">
      <span>${suitSymbol}</span>
    </div>
    <div class="absolute bottom-1 right-2 text-2xl font-bold transform rotate-180 ${colorClass}">
      <span>${rank}</span>
    </div>
  `;

  if (onCardClick) {
    cardDiv.addEventListener('click', () => onCardClick(card));
    cardDiv.addEventListener('keydown', (e) => {
      if (e.key === 'Enter' || e.key === ' ') {
        e.preventDefault();
        onCardClick(card);
      }
    });
  }

  return cardDiv;
}
