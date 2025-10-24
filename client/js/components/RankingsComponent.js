/**
 * RankingsComponent.js
 * 最終順位を表示するコンポーネント
 */

/**
 * 最終順位をゲーム盤面に表示
 * @param {string} rankingsStr - playerId1:rank1:name1,playerId2:rank2:name2,...
 * @param {string} containerId - 表示先のコンテナID
 */
export function displayFinalRankings(rankingsStr, containerId = 'fieldContainer') {
  console.log('displayFinalRankings開始, rankingsStr:', rankingsStr);
  
  const rankings = [];
  const entries = rankingsStr.split(',');
  console.log('entries:', entries);
  
  for (const entry of entries) {
    const parts = entry.split(':');
    console.log('entry:', entry, 'parts:', parts);
    if (parts.length >= 3) {
      const playerId = parts[0];
      const rank = parts[1];
      const name = parts.slice(2).join(':'); // 名前にコロンが含まれる場合に対応
      rankings.push({
        rank: parseInt(rank),
        name: name,
        playerId: playerId,
      });
    }
  }
  
  console.log('パース後のrankings:', rankings);
  
  // 順位順にソート
  rankings.sort((a, b) => a.rank - b.rank);
  console.log('ソート後のrankings:', rankings);
  
  // fieldContainerに表示
  const container = document.getElementById(containerId);
  console.log('fieldContainer:', container);
  
  if (!container) return;
  
  container.innerHTML = '';
  container.className = 'relative flex flex-col items-center justify-center w-full min-h-[250px] bg-green-800/50 rounded-3xl border-4 border-green-700 p-4';
  container.style.backgroundColor = 'rgba(22, 101, 52, 0.5)';
  container.style.borderColor = '#15803d';
  container.style.borderWidth = '4px';
  container.style.borderRadius = '1.5rem';
  
  // タイトル
  const titleDiv = document.createElement('div');
  titleDiv.style.cssText = 'font-size: 2rem; font-weight: bold; color: #ffd700; margin-bottom: 1.5rem; text-shadow: 2px 2px 4px rgba(0,0,0,0.5);';
  titleDiv.textContent = '🏆 最終順位 🏆';
  container.appendChild(titleDiv);
  
  // 順位リスト
  const rankingsContainer = document.createElement('div');
  rankingsContainer.style.cssText = 'display: flex; flex-direction: column; gap: 0.75rem; width: 100%;';
  
  for (const ranking of rankings) {
    let medal = '';
    let bgColor = '#f8f9fa';
    if (ranking.rank === 1) {
      medal = '🥇';
      bgColor = 'linear-gradient(135deg, #ffd700, #ffed4e)';
    } else if (ranking.rank === 2) {
      medal = '🥈';
      bgColor = 'linear-gradient(135deg, #c0c0c0, #e8e8e8)';
    } else if (ranking.rank === 3) {
      medal = '🥉';
      bgColor = 'linear-gradient(135deg, #cd7f32, #e8a87c)';
    }
    
    const rankDiv = document.createElement('div');
    rankDiv.style.cssText = `
      background: ${bgColor};
      padding: 1rem;
      border-radius: 0.5rem;
      display: flex;
      align-items: center;
      justify-content: space-between;
      box-shadow: 0 4px 6px rgba(0,0,0,0.2);
      max-width: 400px;
      margin: 0 auto;
      width: 100%;
    `;
    
    const leftSpan = document.createElement('span');
    leftSpan.style.cssText = 'font-size: 1.5rem; font-weight: bold; color: #333;';
    leftSpan.textContent = `${medal} ${ranking.rank}位`;
    
    const rightSpan = document.createElement('span');
    rightSpan.style.cssText = 'font-size: 1.25rem; font-weight: bold; color: #333;';
    rightSpan.textContent = ranking.name;
    
    rankDiv.appendChild(leftSpan);
    rankDiv.appendChild(rightSpan);
    rankingsContainer.appendChild(rankDiv);
  }
  
  container.appendChild(rankingsContainer);
  console.log('displayFinalRankings完了');
}
