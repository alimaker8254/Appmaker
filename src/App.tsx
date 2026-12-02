import { useState, type CSSProperties } from 'react'
import {
  Activity, ArrowLeft, Bell, CalendarDays, ChevronLeft, ChevronRight,
  CircleDot, Clock3, Crown, Flame, Goal, Home, Menu, Moon, Search,
  Settings2, Shield, Shirt, Sun, RefreshCw, Trophy, Users, X
} from 'lucide-react'

type Tab = 'home' | 'leagues' | 'teams' | 'tactics' | 'stats'

const matches = [
  { league: 'لیگ برتر انگلیس', time: 'امروز · ۲۰:۳۰', home: 'منچسترسیتی', away: 'آرسنال', homeScore: '—', awayScore: '—', live: false, color1: '#70b5ff', color2: '#e94c4c' },
  { league: 'لالیگا اسپانیا', time: 'زنده · دقیقه ۶۷', home: 'رئال مادرید', away: 'بارسلونا', homeScore: '۲', awayScore: '۱', live: true, color1: '#f5d35d', color2: '#d94b55' },
  { league: 'سری آ ایتالیا', time: 'امروز · ۲۲:۴۵', home: 'اینتر', away: 'میلان', homeScore: '—', awayScore: '—', live: false, color1: '#3e8bdf', color2: '#e45b52' },
]

const leagues = [
  { name: 'Premier League', country: 'انگلستان', teams: 20, mark: 'PL', color: '#7651c9' },
  { name: 'LaLiga', country: 'اسپانیا', teams: 20, mark: 'LL', color: '#e66b38' },
  { name: 'Serie A', country: 'ایتالیا', teams: 20, mark: 'A', color: '#347ed1' },
  { name: 'Bundesliga', country: 'آلمان', teams: 18, mark: 'BL', color: '#dc4545' },
  { name: 'UEFA Champions League', country: 'اروپا', teams: 36, mark: 'UCL', color: '#3c65c7' },
]

const clubs = [
  { name: 'Real Madrid', country: 'Spain', short: 'RMA', color: '#e4c96e', logo: 'https://crests.football-data.org/86.png' },
  { name: 'Manchester City', country: 'England', short: 'MCI', color: '#68b7dc', logo: 'https://crests.football-data.org/65.png' },
  { name: 'Barcelona', country: 'Spain', short: 'BAR', color: '#a94b72', logo: 'https://crests.football-data.org/81.png' },
  { name: 'Bayern Munich', country: 'Germany', short: 'BAY', color: '#d94a4a', logo: 'https://crests.football-data.org/5.png' },
  { name: 'Liverpool', country: 'England', short: 'LIV', color: '#d94d4d', logo: 'https://crests.football-data.org/64.png' },
  { name: 'Inter', country: 'Italy', short: 'INT', color: '#4387cf', logo: 'https://crests.football-data.org/108.png' },
  { name: 'Arsenal', country: 'England', short: 'ARS', color: '#db4545', logo: 'https://crests.football-data.org/57.png' },
  { name: 'Chelsea', country: 'England', short: 'CHE', color: '#397bc9', logo: 'https://crests.football-data.org/61.png' },
  { name: 'Manchester United', country: 'England', short: 'MUN', color: '#d94d4d', logo: 'https://crests.football-data.org/66.png' },
  { name: 'Paris Saint-Germain', country: 'France', short: 'PSG', color: '#4778bc', logo: 'https://crests.football-data.org/524.png' },
  { name: 'Juventus', country: 'Italy', short: 'JUV', color: '#aeb4b1', logo: 'https://crests.football-data.org/109.png' },
  { name: 'Borussia Dortmund', country: 'Germany', short: 'BVB', color: '#e6c63c', logo: 'https://crests.football-data.org/4.png' },
  { name: 'Atlético Madrid', country: 'Spain', short: 'ATM', color: '#d94d5a', logo: 'https://crests.football-data.org/78.png' },
  { name: 'AC Milan', country: 'Italy', short: 'MIL', color: '#d94d4d', logo: 'https://crests.football-data.org/98.png' },
  { name: 'Napoli', country: 'Italy', short: 'NAP', color: '#4c9bd4', logo: 'https://crests.football-data.org/113.png' },
  { name: 'Tottenham Hotspur', country: 'England', short: 'TOT', color: '#7894bc', logo: 'https://crests.football-data.org/73.png' },
  { name: 'Bayer Leverkusen', country: 'Germany', short: 'B04', color: '#d94d4d', logo: 'https://crests.football-data.org/3.png' },
  { name: 'Benfica', country: 'Portugal', short: 'BEN', color: '#d94d4d', logo: 'https://crests.football-data.org/190.png' },
  { name: 'FC Porto', country: 'Portugal', short: 'POR', color: '#4387cf', logo: 'https://crests.football-data.org/503.png' },
  { name: 'Ajax', country: 'Netherlands', short: 'AJA', color: '#d94d4d', logo: 'https://crests.football-data.org/678.png' },
]

function Crest({ label, color, small = false, src }: { label: string; color: string; small?: boolean; src?: string }) {
  return <div className={small ? 'crest crest-small' : 'crest'} style={{ '--crest': color } as CSSProperties}>{src ? <img src={src} alt={label + ' crest'} loading="lazy" onError={event => { event.currentTarget.style.display = 'none' }} /> : label}</div>
}

function App() {
  const [tab, setTab] = useState<Tab>('home')
  const [dark, setDark] = useState(true)
  const [menuOpen, setMenuOpen] = useState(false)
  const [formation, setFormation] = useState('4-3-3')
  const [search, setSearch] = useState('')

  const nav = [
    { id: 'home' as Tab, label: 'خانه', icon: Home },
    { id: 'leagues' as Tab, label: 'لیگ‌ها', icon: Trophy },
    { id: 'teams' as Tab, label: 'تیم‌ها', icon: Shield },
    { id: 'tactics' as Tab, label: 'تاکتیک‌ها', icon: RefreshCw },
    { id: 'stats' as Tab, label: 'آمار', icon: Activity },
  ]

  const title = nav.find(item => item.id === tab)?.label ?? 'خانه'
  const filteredClubs = clubs.filter(club => club.name.toLowerCase().includes(search.toLowerCase()))

  return (
    <div className={dark ? 'app theme-dark' : 'app theme-light'}>
      <aside className={menuOpen ? 'sidebar sidebar-open' : 'sidebar'}>
        <div className="brand"><div className="brand-mark"><Goal size={23} /></div><div><b>FOOTBALL</b><span>مرکز فوتبال</span></div><button className="icon-btn close-menu" onClick={() => setMenuOpen(false)} aria-label="بستن"><X /></button></div>
        <div className="side-label">منوی اصلی</div>
        <nav className="side-nav">
          {nav.map(item => <button key={item.id} className={tab === item.id ? 'nav-item active' : 'nav-item'} onClick={() => { setTab(item.id); setMenuOpen(false) }}><item.icon size={19} /><span>{item.label}</span>{tab === item.id && <i />}</button>)}
        </nav>
        <div className="sidebar-bottom">
          <div className="upgrade-card"><div className="upgrade-icon"><Crown size={18} /></div><b>فوتبال، فراتر از نتیجه</b><p>همه جزئیات بازی را دنبال کن.</p></div>
          <button className="nav-item"><Settings2 size={19} /><span>تنظیمات</span></button>
          <div className="profile"><div className="avatar">F</div><div><b>کاربر فوتبال</b><span>خوش آمدی!</span></div><ChevronLeft size={17} /></div>
        </div>
      </aside>

      {menuOpen && <button className="scrim" onClick={() => setMenuOpen(false)} aria-label="بستن منو" />}

      <main className="main">
        <header className="topbar">
          <div className="topbar-right"><button className="icon-btn mobile-menu" onClick={() => setMenuOpen(true)} aria-label="منو"><Menu /></button><div className="breadcrumb">فوتبال <ChevronLeft size={14} /> <b>{title}</b></div></div>
          <div className="top-actions">
            <label className="search-box"><Search size={17} /><input value={search} onChange={e => setSearch(e.target.value)} placeholder="جستجوی تیم..." /></label>
            <button className="icon-btn" onClick={() => setDark(!dark)} aria-label="تغییر پوسته">{dark ? <Sun size={19} /> : <Moon size={19} />}</button>
            <button className="icon-btn notification" aria-label="اعلان‌ها"><Bell size={19} /><i /></button>
            <div className="date-chip"><CalendarDays size={16} /><span>چهارشنبه، ۱۲ آذر</span></div>
          </div>
        </header>

        <div className="content">
          <section className="welcome-row">
            <div><div className="eyebrow"><span className="eyebrow-dot" /> فصل فوتبال ۲۰۲۶ / ۲۰۲۷</div><h1>{tab === 'home' ? 'فوتبال، همین‌جا زنده است.' : title}</h1><p>{tab === 'home' ? 'نتایج، رقابت‌ها و لحظه‌های مهم دنیای فوتبال را دنبال کن.' : 'جدیدترین اطلاعات دنیای فوتبال در یک نگاه.'}</p></div>
            <div className="welcome-ball"><div className="ball-glow"><Goal size={42} /></div></div>
          </section>

          {tab === 'home' && <>
            <section className="stats-strip">
              <div className="mini-stat"><div className="stat-icon green"><CircleDot size={18} /></div><div><strong>۱۲</strong><span>مسابقه امروز</span></div></div>
              <div className="mini-stat"><div className="stat-icon orange"><Flame size={18} /></div><div><strong>۳</strong><span>بازی زنده</span></div></div>
              <div className="mini-stat"><div className="stat-icon blue"><Trophy size={18} /></div><div><strong>۸</strong><span>لیگ فعال</span></div></div>
              <div className="mini-stat"><div className="stat-icon purple"><Users size={18} /></div><div><strong>۲۰</strong><span>تیم محبوب</span></div></div>
            </section>
            <section className="section">
              <div className="section-heading"><div><span className="section-kicker">MATCH CENTER</span><h2>مسابقات امروز</h2></div><button className="text-link" onClick={() => setTab('stats')}>همه مسابقات <ArrowLeft size={16} /></button></div>
              <div className="match-grid">{matches.map((match, index) => <article className={match.live ? 'match-card match-live' : 'match-card'} key={match.home}><div className="match-meta"><span>{match.league}</span>{match.live ? <b className="live-tag"><i /> زنده</b> : <span className="match-time"><Clock3 size={13} /> {match.time.split('·')[1]}</span>}</div><div className="match-teams"><div className="team"><Crest label={match.home.slice(0,3)} color={match.color1} /><b>{match.home}</b></div><div className="score"><strong>{match.homeScore}</strong><em>:</em><strong>{match.awayScore}</strong></div><div className="team"><Crest label={match.away.slice(0,3)} color={match.color2} /><b>{match.away}</b></div></div><div className="match-footer"><span>{match.time}</span><button aria-label="جزئیات مسابقه"><ChevronLeft size={16} /></button></div></article>)}</div>
              <p className="demo-note">اطلاعات مسابقات در این نسخه نمایشی است و هنوز به سرویس نتایج زنده متصل نشده است.</p>
            </section>
            <section className="section lower-grid">
              <div className="panel"><div className="section-heading compact"><div><span className="section-kicker">TOP COMPETITIONS</span><h2>رقابت‌های محبوب</h2></div><button className="icon-btn" onClick={() => setTab('leagues')}><ArrowLeft size={17} /></button></div><div className="league-list">{leagues.slice(0,4).map(league => <button className="league-row" key={league.name} onClick={() => setTab('leagues')}><div className="league-mark" style={{ '--league': league.color } as CSSProperties}>{league.mark}</div><div><b>{league.name}</b><span>{league.country} · {league.teams} تیم</span></div><ChevronLeft size={17} /></button>)}</div></div>
              <div className="feature-panel"><div className="feature-orbit"><Trophy size={36} /></div><span className="section-kicker">YOUR GAME, YOUR PASSION</span><h2>هر مسابقه<br/>یک داستان تازه.</h2><p>دنیای فوتبال را با جزئیات بیشتری کشف کن؛ از ترکیب تیم‌ها تا آمار مسابقات.</p><button className="primary-btn" onClick={() => setTab('tactics')}>کشف تاکتیک‌ها <ArrowLeft size={16} /></button></div>
            </section>
          </>}

          {tab === 'leagues' && <section className="section"><div className="section-heading"><div><span className="section-kicker">COMPETITIONS</span><h2>لیگ‌ها و رقابت‌ها</h2></div></div><div className="directory-grid">{leagues.map(league => <article className="directory-card" key={league.name}><div className="league-mark large" style={{ '--league': league.color } as CSSProperties}>{league.mark}</div><div><h3>{league.name}</h3><p>{league.country} · {league.teams} تیم</p></div><button className="icon-btn"><ChevronLeft /></button></article>)}</div><p className="demo-note">فهرست لیگ‌ها در نسخه اولیه نمایشی است.</p></section>}

          {tab === 'teams' && <section className="section"><div className="section-heading"><div><span className="section-kicker">CLUB DIRECTORY</span><h2>تیم‌های فوتبال</h2></div><span className="result-count">{filteredClubs.length} تیم</span></div><div className="directory-grid">{filteredClubs.map(club => <article className="directory-card" key={club.short}><Crest label={club.short} color={club.color} src={club.logo} /><div><h3>{club.name}</h3><p>{club.country}</p></div><button className="icon-btn"><ChevronLeft /></button></article>)}</div>{filteredClubs.length === 0 && <div className="empty-state">تیمی با این نام پیدا نشد.</div>}</section>}

          {tab === 'tactics' && <section className="section tactics-layout"><div className="tactics-panel"><div className="section-heading"><div><span className="section-kicker">TACTICAL BOARD</span><h2>ترکیب و تاکتیک</h2></div><select value={formation} onChange={e => setFormation(e.target.value)}><option>4-3-3</option><option>4-4-2</option><option>3-5-2</option><option>4-2-3-1</option></select></div><div className="pitch"><div className="pitch-line halfway" /><div className="center-circle" /><div className="box-area top-box" /><div className="box-area bottom-box" /><div className="goal-area top-goal" /><div className="goal-area bottom-goal" />{(formation === '4-3-3' ? [[50,9],[18,29],[39,25],[61,25],[82,29],[32,51],[50,48],[68,51],[20,78],[50,83],[80,78]] : formation === '4-4-2' ? [[50,9],[18,29],[39,25],[61,25],[82,29],[18,51],[39,51],[61,51],[82,51],[37,79],[63,79]] : formation === '3-5-2' ? [[50,9],[27,29],[50,26],[73,29],[12,52],[31,51],[50,48],[69,51],[88,52],[38,79],[62,79]] : [[50,9],[18,29],[39,25],[61,25],[82,29],[38,45],[62,45],[20,72],[40,68],[60,68],[80,72]]).map(([x,y],i) => <div className="player-dot" style={{left:x+'%',top:y+'%'}} key={i}><Shirt size={15} fill="currentColor" /><span>{i+1}</span></div>)}</div><div className="pitch-caption"><span><i /> ۱۱ بازیکن</span><span>چیدمان {formation}</span></div></div><aside className="tactics-info"><div className="info-icon"><RefreshCw size={23} /></div><h3>زمین بازی توست</h3><p>سیستم موردنظرت را انتخاب کن و چینش بازیکنان را روی زمین ببین.</p><div className="formation-summary"><span>سیستم انتخاب‌شده</span><b>{formation}</b></div><div className="formation-summary"><span>تعداد بازیکنان</span><b>۱۱ نفر</b></div></aside></section>}

          {tab === 'stats' && <section className="section"><div className="section-heading"><div><span className="section-kicker">MATCH & PERFORMANCE</span><h2>آمار و نتایج</h2></div></div><div className="stats-cards"><div className="panel stat-detail"><span>مسابقات ثبت‌شده</span><strong>۱۲</strong><small>در برنامه امروز</small></div><div className="panel stat-detail"><span>گل‌های به ثمر رسیده</span><strong>۲۸</strong><small>آمار نمونه</small></div><div className="panel stat-detail"><span>میانگین گل</span><strong>۲.۳</strong><small>به ازای هر مسابقه</small></div></div><div className="panel results-panel"><h3>آخرین نتایج نمونه</h3>{matches.filter(m=>m.live).map(m=><div className="result-row" key={m.home}><span>{m.home}</span><b>{m.homeScore} - {m.awayScore}</b><span>{m.away}</span></div>)}</div><p className="demo-note">این آمار صرفاً برای نمایش رابط کاربری است.</p></section>}
          <footer className="footer"><span>FOOTBALL APP · نسخه ۰.۱.۰</span><span>ساخته‌شده برای عاشقان فوتبال <span className="heart">♥</span></span></footer>
        </div>
      </main>
    </div>
  )
}

export default App
