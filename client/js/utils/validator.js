/**
 * 入力検証関連のユーティリティ
 * @module validator
 */

/**
 * プレイヤー名のバリデーション
 * @param {string} name - プレイヤー名
 * @returns {{valid: boolean, error: string|null}}
 */
export function validatePlayerName(name) {
  if (!name || name.trim().length === 0) {
    return { valid: false, error: 'プレイヤー名を入力してください' };
  }
  if (name.length > 20) {
    return { valid: false, error: 'プレイヤー名は20文字以内にしてください' };
  }
  return { valid: true, error: null };
}

/**
 * 部屋IDのバリデーション
 * @param {string} roomId - 部屋ID
 * @returns {{valid: boolean, error: string|null}}
 */
export function validateRoomId(roomId) {
  if (!roomId) {
    return { valid: true, error: null }; // 空の場合は自動生成
  }
  if (!/^[a-zA-Z0-9-_]+$/.test(roomId)) {
    return { valid: false, error: '部屋IDは英数字、ハイフン、アンダースコアのみ使用可能です' };
  }
  return { valid: true, error: null };
}

/**
 * カード入力のバリデーション
 * @param {string} input - カード入力
 * @returns {{valid: boolean, error: string|null, cards: string[]}}
 */
export function validateCardInput(input) {
  if (!input || input.trim().length === 0) {
    return { valid: false, error: 'カードを入力してください', cards: [] };
  }
  
  const cards = input.split(',').map(c => c.trim()).filter(c => c.length > 0);
  
  if (cards.length === 0) {
    return { valid: false, error: '有効なカードを入力してください', cards: [] };
  }
  
  // 各カードのフォーマットを検証
  const validCardPattern = /^(10|[2-9TJQKA])[SHDC]$/;
  for (const card of cards) {
    if (!validCardPattern.test(card)) {
      return { valid: false, error: `無効なカード形式: ${card}`, cards: [] };
    }
  }
  
  return { valid: true, error: null, cards };
}
