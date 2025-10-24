/**
 * プレイヤー情報コンポーネント
 * @module PlayerInfoComponent
 */

/**
 * PlayerInfoComponent: プレイヤー情報カードを生成
 * @param {Object} playerInfo - プレイヤー情報
 * @param {number} playerInfo.seat - 座席番号
 * @param {string} playerInfo.name - プレイヤー名
 * @param {number} playerInfo.remainingCards - 残りカード数
 * @param {boolean} playerInfo.isCurrentTurn - 現在のターンかどうか
 * @param {boolean} playerInfo.isFinished - 上がっているかどうか
 * @param {string} playerInfo.rankTitle - 称号
 * @param {boolean} playerInfo.isCpu - CPUプレイヤーかどうか
 * @returns {HTMLElement} プレイヤー情報要素
 */
export function createPlayerInfoElement(playerInfo) {
  const {
    seat,
    name,
    remainingCards,
    isCurrentTurn,
    isFinished,
    rankTitle,
    isCpu
  } = playerInfo;

  const div = document.createElement('div');
  div.className = 'player-info-card';
  div.style.cssText = `
    background: ${isCurrentTurn ? '#fef3c7' : 'white'};
    border: ${isCurrentTurn ? '3px solid #fbbf24' : '2px solid #d1d5db'};
    border-radius: 0.5rem;
    padding: 1rem;
    box-shadow: 0 4px 6px -1px rgba(0,0,0,0.1);
    min-width: 150px;
  `;
  
  div.setAttribute('role', 'article');
  div.setAttribute('aria-label', `プレイヤー ${name}`);

  const nameDiv = document.createElement('div');
  nameDiv.style.cssText = 'font-weight: bold; font-size: 1.125rem; margin-bottom: 0.5rem;';
  nameDiv.textContent = name;

  const cardsDiv = document.createElement('div');
  cardsDiv.style.cssText = 'font-size: 0.875rem; color: #6b7280;';
  cardsDiv.textContent = `残り: ${remainingCards}枚`;
  cardsDiv.setAttribute('aria-live', 'polite');

  const statusDiv = document.createElement('div');
  statusDiv.style.cssText = 'font-size: 0.75rem; margin-top: 0.25rem;';
  
  if (isFinished) {
    statusDiv.style.color = '#10b981';
    statusDiv.textContent = '✓ 上がり';
  } else if (isCurrentTurn) {
    statusDiv.style.color = '#f59e0b';
    statusDiv.textContent = '▶ ターン中';
  } else if (isCpu) {
    statusDiv.style.color = '#6b7280';
    statusDiv.textContent = '🤖 CPU';
  }

  div.appendChild(nameDiv);
  div.appendChild(cardsDiv);
  if (statusDiv.textContent) {
    div.appendChild(statusDiv);
  }

  return div;
}

/**
 * 全プレイヤー情報を表示
 * @param {Object[]} playersData - プレイヤーデータ配列
 * @param {string} containerId - 表示先コンテナID
 */
export function renderPlayersInfo(playersData, containerId = 'playersContainer') {
  const container = document.getElementById(containerId);
  if (!container) {
    console.warn(`コンテナ #${containerId} が見つかりません`);
    return;
  }

  container.innerHTML = '';
  container.className = 'flex flex-wrap gap-2 p-4';
  container.setAttribute('role', 'region');
  container.setAttribute('aria-label', 'プレイヤー情報');

  if (!playersData || playersData.length === 0) {
    const emptyMessage = document.createElement('p');
    emptyMessage.textContent = '参加者がいません';
    container.appendChild(emptyMessage);
    return;
  }

  playersData.forEach(playerInfo => {
    const playerElement = createPlayerInfoElement(playerInfo);
    container.appendChild(playerElement);
  });
}
