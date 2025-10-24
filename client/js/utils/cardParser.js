/**
 * カードパース関連のユーティリティ
 * @module cardParser
 */

import { SUIT_SYMBOLS_MAP } from './constants.js';

/**
 * カード文字列をパースしてランクとスートを取得
 * @param {string} card - カード文字列 (例: "7H", "10S", "KD")
 * @returns {{rank: string, suit: string}} ランクとスート
 */
export function parseCard(card) {
  if (!card || card.length < 2) {
    return { rank: '?', suit: '?' };
  }
  // 末尾1文字がスート、それ以外がランク
  const suit = card.slice(-1);
  const rank = card.slice(0, -1);
  return { rank, suit };
}

/**
 * カードの色を判定（ハート・ダイヤは赤）
 * @param {string} suit - スート文字
 * @returns {boolean} 赤いカードならtrue
 */
export function isRedCard(suit) {
  return suit === 'H' || suit === 'D';
}

/**
 * moveからプレフィックス（SINGLE:, PAIR:等）を除去
 * @param {string} move - move文字列 (例: "SINGLE:7H", "PAIR:8S,8D")
 * @returns {string} カード部分のみの文字列
 */
export function removeMovePrefix(move) {
  if (!move) return move;
  // コロンが含まれている場合はコロン以降を返す
  if (move.includes(':')) {
    return move.split(':')[1];
  }
  return move;
}

/**
 * カード配列をフォーマットされたmove文字列に変換
 * @param {string[]} cards - カード配列
 * @returns {string} フォーマットされた文字列 (例: "SINGLE:7H", "PAIR:8S,8D")
 */
export function formatMove(cards) {
  if (!cards || cards.length === 0) return '';
  
  const cardsStr = Array.isArray(cards) ? cards.join(',') : cards;
  const cardArray = cardsStr.split(',').map(c => c.trim()).filter(c => c.length > 0);
  
  if (cardArray.length === 1) {
    return `SINGLE:${cardArray[0]}`;
  } else if (cardArray.length === 2) {
    return `PAIR:${cardArray.join(',')}`;
  } else if (cardArray.length === 3) {
    return `TRIPLE:${cardArray.join(',')}`;
  } else if (cardArray.length === 4) {
    return `QUADRUPLE:${cardArray.join(',')}`;
  } else if (cardArray.length >= 3) {
    // 3枚以上は連続とみなす（実際の検証はサーバー側で）
    return `SEQUENCE:${cardArray.join(',')}`;
  }

  return cardsStr; // フォールバック
}

/**
 * moveからカード配列を抽出
 * @param {string} move - move文字列
 * @returns {string[]} カード配列
 */
export function extractCardsFromMove(move) {
  if (!move || move === 'PASS') return [];
  const cardsOnly = removeMovePrefix(move);
  return cardsOnly.split(',').map(c => c.trim()).filter(c => c.length > 0);
}

/**
 * スート記号を取得
 * @param {string} suit - スート文字
 * @returns {string} スート記号
 */
export function getSuitSymbol(suit) {
  return SUIT_SYMBOLS_MAP[suit] || '?';
}
