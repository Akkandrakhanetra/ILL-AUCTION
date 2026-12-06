
import { useState, useEffect, useRef } from 'react'
import {
  ArrowRight,
  Trophy,
  Users,
  Gavel,
  ShieldCheck,
  Zap,
  ChevronRight,
  Globe,
  Crown,
  CircleDot,
  Menu,
  X,
  Swords,
  Wallet,
  Clock3,
  UsersRound,
  Plus,
  LogIn,
  Check,
  Bot,
  Copy,
  ArrowLeft,
  Plane,
} from 'lucide-react'

import './App.css'

const teams = [
  { name: 'Mumbai Indians', short: 'MI', color: '#1689E8', city: 'MUMBAI' },
  { name: 'Chennai Super Kings', short: 'CSK', color: '#F6C900', city: 'CHENNAI' },
  { name: 'Royal Challengers Bengaluru', short: 'RCB', color: '#E32636', city: 'BENGALURU' },
  { name: 'Kolkata Knight Riders', short: 'KKR', color: '#A879D8', city: 'KOLKATA' },
  { name: 'Rajasthan Royals', short: 'RR', color: '#E45B9A', city: 'RAJASTHAN' },
  { name: 'Sunrisers Hyderabad', short: 'SRH', color: '#F47721', city: 'HYDERABAD' },
  { name: 'Delhi Capitals', short: 'DC', color: '#3C80D9', city: 'DELHI' },
  { name: 'Punjab Kings', short: 'PBKS', color: '#D92E45', city: 'PUNJAB' },
  { name: 'Gujarat Titans', short: 'GT', color: '#4C9BA8', city: 'GUJARAT' },
  { name: 'Lucknow Super Giants', short: 'LSG', color: '#32A9B9', city: 'LUCKNOW' },
]

const features = [
  {
    icon: Gavel,
    title: 'LIVE PLAYER AUCTION',
    description: 'Experience real-time bidding, auction timers and intense competition.',
  },
  {
    icon: Zap,
    title: 'EXPERT AI MANAGERS',
    description: 'Challenge intelligent AI franchises with strategic bidding decisions.',
  },
  {
    icon: ShieldCheck,
    title: 'SECRET AI STRATEGY',
    description: 'Hidden AI target prices and unpredictable bidding battles.',
  },
  {
    icon: Trophy,
    title: 'TEAM ANALYSIS',
    description: 'Build your playing XI and analyse your squad combination.',
  },
]

function App() {
  const [roomStep, setRoomStep] = useState(null)
  const [auctionMode, setAuctionMode] = useState(null)
  const [managerCount, setManagerCount] = useState(4)
  const [roomCodeInput, setRoomCodeInput] = useState('')
  const [generatedCode, setGeneratedCode] = useState('')
  const [selectedTeam, setSelectedTeam] = useState(null)
  const [mobileMenu, setMobileMenu] = useState(false)
  const [copied, setCopied] = useState(false)
  const [displayName, setDisplayName] = useState('Manager')
  const [roomError, setRoomError] = useState('')
  const [isLoading, setIsLoading] = useState(false)
  const [roomData, setRoomData] = useState(null)
  const [managerKey, setManagerKey] = useState('')
  const [liveData, setLiveData] = useState(null)
  const [soldAnnouncement, setSoldAnnouncement] = useState(null)
  const previousSoldCount = useRef(null)
  const [liveError, setLiveError] = useState('')
  const [liveBusy, setLiveBusy] = useState(false)
  const [bidSubmitting, setBidSubmitting] = useState(false)
  const [setSelectionBusy, setSetSelectionBusy] = useState(false)
  const [setSelectionError, setSetSelectionError] = useState('')
  const [auctionControlBusy, setAuctionControlBusy] = useState(false)
  const [arenaPanel, setArenaPanel] = useState('MY_SQUAD')
  const [selectedSquadTeamId, setSelectedSquadTeamId] = useState(null)
  const [playingXI, setPlayingXI] = useState([])
  const [xiCaptain, setXiCaptain] = useState('')
  const [xiWicketkeeper, setXiWicketkeeper] = useState('')
  const xiStorageKey = 'illAuctionPlayingXI:' + (localStorage.getItem('illAuctionRoomCode') || 'new')
  const [xiLoadedKey, setXiLoadedKey] = useState('')

  useEffect(() => {
    try {
      const saved = JSON.parse(localStorage.getItem(xiStorageKey) || 'null')
      setPlayingXI(Array.isArray(saved?.players) ? saved.players : [])
      setXiCaptain(saved?.captain || '')
      setXiWicketkeeper(saved?.wicketkeeper || '')
    } catch {
      setPlayingXI([])
      setXiCaptain('')
      setXiWicketkeeper('')
    }
    setXiLoadedKey(xiStorageKey)
  }, [xiStorageKey])

  useEffect(() => {
    if (xiLoadedKey !== xiStorageKey) return
    localStorage.setItem(xiStorageKey, JSON.stringify({ players: playingXI, captain: xiCaptain, wicketkeeper: xiWicketkeeper }))
  }, [xiStorageKey, xiLoadedKey, playingXI, xiCaptain, xiWicketkeeper])
  const [clockNow, setClockNow] = useState(Date.now())

  const closeRoom = () => {
    setRoomStep(null)
    setAuctionMode(null)
    setManagerCount(4)
    setRoomCodeInput('')
    setGeneratedCode('')
    setSelectedTeam(null)
    setCopied(false)
    setRoomError('')
    setRoomData(null)
    setManagerKey('')
  }

  const openRoom = () => {
    setRoomStep('mode')
    setAuctionMode(null)
    setSelectedTeam(null)
    setRoomError('')
  }

  const scrollTo = (id) => {
    document.getElementById(id)?.scrollIntoView({ behavior: 'smooth' })
    setMobileMenu(false)
  }

  const chooseMode = (mode) => {
    setAuctionMode(mode)
    setManagerCount(mode === 'create' ? 4 : 1)
    setRoomData(null)
    setGeneratedCode('')
    setRoomCodeInput('')
    setRoomError('')
    setRoomStep(mode)
  }

  const API_URL = 'http://localhost:8080/api/auction/rooms'

  const apiRequest = async (url, options = {}) => {
    const response = await fetch(url, {
      ...options,
      headers: {
        'Content-Type': 'application/json',
        ...(options.headers || {}),
      },
    })

    const data = await response.json().catch(() => ({}))

    if (!response.ok) {
      throw new Error(data.message || `Request failed (${response.status})`)
    }

    return data
  }

  const createRoom = async (mode) => {
    setIsLoading(true)
    setRoomError('')

    try {
      const data = await apiRequest(API_URL, {
        method: 'POST',
        body: JSON.stringify({
          roomName: mode === 'QUICK' ? 'Quick Auction' : 'Private Auction',
          auctionMode: mode,
          humanManagerLimit: managerCount,
        }),
      })

      setRoomData(data)
      setGeneratedCode(data.roomCode)
      return data
    } catch (error) {
      setRoomError(error.message || 'Unable to create auction room.')
      return null
    } finally {
      setIsLoading(false)
    }
  }

  const createDemoRoom = async () => {
    const data = await createRoom('PRIVATE')
    if (data) setRoomStep('created')
  }

  const continueToFranchises = async () => {
    setRoomError('')

    if (auctionMode === 'quick' && !roomData?.roomCode) {
      const data = await createRoom('QUICK')
      if (!data) return
    }

    if (auctionMode === 'join') {
      setIsLoading(true)
      try {
        const data = await apiRequest(
          `${API_URL}/${encodeURIComponent(roomCodeInput.trim())}`
        )
        setRoomData(data)
      } catch (error) {
        setRoomError(error.message || 'Unable to find this room.')
        setIsLoading(false)
        return
      }
      setIsLoading(false)
    }

    setRoomStep(selectedTeam ? 'confirm' : 'franchise')
  }

  const joinSelectedFranchise = async () => {
    if (!selectedTeam || !generatedCode && !roomCodeInput.trim()) return

    const code = auctionMode === 'join' ? roomCodeInput.trim() : generatedCode
    setIsLoading(true)
    setRoomError('')

    try {
      const data = await apiRequest(
        `${API_URL}/${encodeURIComponent(code)}/join`,
        {
          method: 'POST',
          body: JSON.stringify({
            displayName: displayName.trim(),
            franchiseShortName: selectedTeam.short,
            managerRole: 'MANAGER',
          }),
        }
      )

      setManagerKey(data.managerKey)
      localStorage.setItem('illAuctionManagerKey', data.managerKey)
      localStorage.setItem('illAuctionRoomCode', data.roomCode)
      setRoomData((previous) => ({ ...previous, ...data }))
      setRoomStep('launch')
    } catch (error) {
      setRoomError(error.message || 'Unable to join this franchise.')
    } finally {
      setIsLoading(false)
    }
  }

  const resumeExistingRoom = async () => {
    const code = localStorage.getItem('illAuctionRoomCode')
    const key = localStorage.getItem('illAuctionManagerKey')

    if (!code || !key) {
      setRoomError('No saved auction session found in this browser tab.')
      setRoomStep('mode')
      return
    }

    setIsLoading(true)
    setRoomError('')

    try {
      const data = await apiRequest(`${API_URL}/${encodeURIComponent(code)}/live`)
      setManagerKey(key)
      setGeneratedCode(code)
      setRoomData({ roomCode: code })
      setLiveData(data)

      const humanTeam = (data.franchises || []).find(f => f.humanControlled)
      if (humanTeam) {
        const short = typeof humanTeam.franchise === 'string'
          ? humanTeam.franchise
          : humanTeam.franchise?.shortName
        setSelectedTeam(teams.find(t => t.short === short) || {
          name: humanTeam.name || 'Your franchise',
          short: short || 'PBKS',
          color: '#D92E45'
        })
      }

      setRoomStep(['LIVE', 'PAUSED'].includes(String(data.status).toUpperCase()) ? 'live' : 'launch')
    } catch (error) {
      setRoomError(error.message || 'Unable to reconnect to your saved room.')
    } finally {
      setIsLoading(false)
    }
  }

  const startLiveAuction = async () => {
    const code = localStorage.getItem('illAuctionRoomCode')
    const key = localStorage.getItem('illAuctionManagerKey')

    if (!code || !key) {
      setRoomError('Saved room credentials are missing. Please do not create another room.')
      return
    }

    setLiveBusy(true)
    setRoomError('')

    try {
      let live = await apiRequest(`${API_URL}/${encodeURIComponent(code)}/live`)

      if (String(live.status).toUpperCase() !== 'LIVE') {
        const lots = await apiRequest(`${API_URL}/${encodeURIComponent(code)}/lots`)

        if (!Array.isArray(lots) || lots.length === 0) {
          await apiRequest(`${API_URL}/${encodeURIComponent(code)}/lots/generate`, {
            method: 'POST'
          })
        }

        await apiRequest(`${API_URL}/${encodeURIComponent(code)}/start`, {
          method: 'POST',
          body: JSON.stringify({ managerKey: key })
        })
      }

      live = await apiRequest(`${API_URL}/${encodeURIComponent(code)}/live`)
      setLiveData(live)
      setRoomStep('live')
    } catch (error) {
      setRoomError(error.message || 'Unable to start the live auction.')
    } finally {
      setLiveBusy(false)
    }
  }

  const selectAuctionSet = async (participationMode) => {
    const code = localStorage.getItem('illAuctionRoomCode')
    const key = localStorage.getItem('illAuctionManagerKey')
    if (!code || !key) {
      setSetSelectionError('Saved room credentials are missing.')
      return
    }

    setSetSelectionBusy(true)
    setSetSelectionError('')
    setLiveError('')

    try {
      await apiRequest(`${API_URL}/${encodeURIComponent(code)}/sets/select`, {
        method: 'POST',
        body: JSON.stringify({
          managerKey: key,
          participationMode
        })
      })

      const updated = await apiRequest(
        `${API_URL}/${encodeURIComponent(code)}/live`
      )
      setLiveData(updated)
    } catch (error) {
      setSetSelectionError(error.message || 'Unable to select this auction set.')
    } finally {
      setSetSelectionBusy(false)
    }
  }

  const submitLiveBid = async () => {
    const code = localStorage.getItem('illAuctionRoomCode')
    const key = localStorage.getItem('illAuctionManagerKey')
    const lot = liveData?.currentLot

    if (!code || !key || !lot?.lotId) return

    const current = Number(lot.currentBid ?? lot.basePrice)
    const increment = current < 1 ? 0.05 : current < 2 ? 0.10 : current < 5 ? 0.20 : 0.25
    const amount = Number((current + increment).toFixed(2))

    setBidSubmitting(true)
    setLiveError('')

    try {
      await apiRequest(
        `${API_URL}/${encodeURIComponent(code)}/lots/${lot.lotId}/bid`,
        {
          method: 'POST',
          body: JSON.stringify({ managerKey: key, amount })
        }
      )
      const updated = await apiRequest(`${API_URL}/${encodeURIComponent(code)}/live`)
      setLiveData(updated)
    } catch (error) {
      setLiveError(error.message || 'Your bid could not be placed.')
    } finally {
      setBidSubmitting(false)
    }
  }

  const submitMySquad = async () => {
    const code = localStorage.getItem('illAuctionRoomCode')
    const key = localStorage.getItem('illAuctionManagerKey')
    if (!code || !key) {
      setLiveError('Saved room credentials are missing.')
      return
    }
    if (!window.confirm('Submit your 18-player squad? AI will manage your franchise from now on.')) return

    setAuctionControlBusy(true)
    setLiveError('')
    try {
      await apiRequest(`${API_URL}/${encodeURIComponent(code)}/submit-squad`, {
        method: 'POST',
        body: JSON.stringify({ managerKey: key })
      })
      const updated = await apiRequest(`${API_URL}/${encodeURIComponent(code)}/live`)
      setLiveData(updated)
    } catch (error) {
      setLiveError(error.message || 'Unable to submit your squad.')
    } finally {
      setAuctionControlBusy(false)
    }
  }

  const exitToLobby = () => {
    setRoomStep(null)
    setLiveError('')
    setRoomError('')
  }

  const runAuctionControl = async (path) => {
    const code = localStorage.getItem('illAuctionRoomCode')
    const key = localStorage.getItem('illAuctionManagerKey')
    if (!code || !key) {
      setLiveError('Saved room credentials are missing.')
      return
    }

    setAuctionControlBusy(true)
    setLiveError('')
    try {
      await apiRequest(`${API_URL}/${encodeURIComponent(code)}${path}`, {
        method: 'POST',
        body: JSON.stringify({ managerKey: key })
      })
      const updated = await apiRequest(`${API_URL}/${encodeURIComponent(code)}/live`)
      setLiveData(updated)
    } catch (error) {
      setLiveError(error.message || 'Auction control failed.')
    } finally {
      setAuctionControlBusy(false)
    }
  }

  const pauseAuction = () => runAuctionControl('/pause')
  const resumeAuction = () => runAuctionControl('/resume')
  const simulateAllAuction = () => runAuctionControl('/simulate-all')
  const nextPlayer = () => runAuctionControl('/next-player')

  const skipCurrentPlayer = () => {
    if (activeLot?.lotId) runAuctionControl(`/lots/${activeLot.lotId}/skip`)
  }

  useEffect(() => {
    if (roomStep !== 'live') return

    const code = localStorage.getItem('illAuctionRoomCode')
    if (!code) return

    let active = true
    const refresh = async () => {
      try {
        const data = await apiRequest(`${API_URL}/${encodeURIComponent(code)}/live`)
        if (active) setLiveData(data)
      } catch (error) {
        if (active) setLiveError(error.message || 'Live updates temporarily unavailable.')
      }
    }

    refresh()
    const timer = setInterval(refresh, 1500)
    return () => {
      active = false
      clearInterval(timer)
    }
  }, [roomStep])

  useEffect(() => {
    if (liveData?.soldCount == null) return
    const count = Number(liveData.soldCount)
    if (previousSoldCount.current === null) {
      previousSoldCount.current = count
      return
    }
    if (count > previousSoldCount.current) {
      const latest = (liveData.soldPlayers || [])
        .slice()
        .sort((a, b) => Date.parse(b.closedAt || 0) - Date.parse(a.closedAt || 0))[0]
      if (latest) setSoldAnnouncement(latest)
    }
    previousSoldCount.current = count
  }, [liveData?.soldCount, liveData?.soldPlayers])

  useEffect(() => {
    if (!soldAnnouncement) return
    const timer = setTimeout(() => setSoldAnnouncement(null), 6500)
    return () => clearTimeout(timer)
  }, [soldAnnouncement])

  const selectFranchise = (team) => {
    setSelectedTeam(team)
    setRoomStep('confirm')
  }

  const copyRoomCode = async () => {
    try {
      await navigator.clipboard.writeText(generatedCode)
      setCopied(true)
    } catch {
      setCopied(false)
    }
  }

  useEffect(() => {
    if (roomStep !== 'live') return
    const timer = setInterval(() => setClockNow(Date.now()), 250)
    return () => clearInterval(timer)
  }, [roomStep])

  const humanManagers = managerCount
  const aiManagers = 10 - humanManagers
  const activeLot = liveData?.currentLot
  const secondsRemaining = String(liveData?.status).toUpperCase() === 'PAUSED'
    ? Number(liveData?.pausedRemainingSeconds ?? 0)
    : activeLot?.nominatedAt
      ? Math.max(0, Math.ceil((Date.parse(activeLot.nominatedAt) + (Number(liveData?.bidTimerSeconds) || 15) * 1000 - clockNow) / 1000))
      : Number(liveData?.bidTimerSeconds) || 15
  const gapSecondsRemaining = !activeLot && liveData?.nextLotAt
    ? Math.max(0, Math.ceil((Date.parse(liveData.nextLotAt) - clockNow) / 1000))
    : 0
  const inIntermission = !activeLot && Boolean(liveData?.nextLotAt) && String(liveData?.status).toUpperCase() === 'LIVE'
  const leadingFranchise = (liveData?.franchises || []).find(
    team => String(team.roomFranchiseId) === String(activeLot?.leadingRoomFranchiseId)
  )
  const currentBidAmount = Number(activeLot?.currentBid ?? activeLot?.basePrice ?? 0)
  const humanFranchise = (liveData?.franchises || []).find(team => team.humanControlled)
  const renderSquadGroups = (squad = []) => (
    <div className="arena-role-groups">
      {[
        ['BATTER', 'BATTERS'],
        ['ALL_ROUNDER', 'ALL-ROUNDERS'],
        ['WICKETKEEPER', 'WICKETKEEPERS'],
        ['BOWLER', 'BOWLERS'],
      ].map(([role, title]) => {
        const players = squad.filter(p => String(p.role || '').toUpperCase() === role)
        return (
          <section className="arena-role-section" key={role}>
            <div className="arena-role-heading"><strong>{title}</strong><span>{players.length} PLAYERS</span></div>
            {players.length ? (
              <div className="arena-squad-grid">
                {players.map((p, i) => (
                  <article className="arena-squad-card" key={p.playerId || i}>
                    <div><strong>{p.playerName}</strong><span>{p.country || role}</span></div>
                    <strong>₹{Number(p.purchasePrice || 0).toFixed(2)} Cr</strong>
                  </article>
                ))}
              </div>
            ) : <p className="arena-empty">No players yet.</p>}
          </section>
        )
      })}
    </div>
  )

  const mySquad = humanFranchise?.squad || []
  const selectedXIPlayers = mySquad.filter(p => playingXI.includes(String(p.playerId)))
  const xiOverseasCount = selectedXIPlayers.filter(p => p.overseas).length
  const toggleXIPlayer = (player) => {
    const id = String(player.playerId)
    if (playingXI.includes(id)) {
      setPlayingXI(playingXI.filter(x => x !== id))
      if (xiCaptain === id) setXiCaptain('')
      if (xiWicketkeeper === id) setXiWicketkeeper('')
      return
    }
    if (playingXI.length >= 11) return
    if (player.overseas && xiOverseasCount >= 4) return
    setPlayingXI([...playingXI, id])
  }

  const activeSquadTeam = (liveData?.franchises || []).find(
    team => String(team.roomFranchiseId) === String(selectedSquadTeamId)
  ) || humanFranchise || (liveData?.franchises || [])[0]

  return (
    <div className="app">
      <div className="top-line" />

      <header className="navbar">
        <a href="#home" className="brand">
          <div className="brand-mark">
            <Gavel size={23} strokeWidth={2.4} />
          </div>
          <div>
            <div className="brand-name">ILL <span>AUCTION</span></div>
            <div className="brand-subtitle">THE BATTLE FOR THE BEST XI</div>
          </div>
        </a>

        <nav className={`nav-links ${mobileMenu ? 'nav-open' : ''}`}>
          <a href="#home" onClick={() => setMobileMenu(false)}>HOME</a>
          <a href="#franchises" onClick={() => setMobileMenu(false)}>FRANCHISES</a>
          <a href="#features" onClick={() => setMobileMenu(false)}>FEATURES</a>
          <a href="#rules" onClick={() => setMobileMenu(false)}>AUCTION RULES</a>
        </nav>

        <button className="secondary-button" onClick={resumeExistingRoom}>
          RESUME AUCTION
        </button>
        <button className="nav-button" onClick={openRoom}>
          START AUCTION <ArrowRight size={15} />
        </button>

        <button
          className="mobile-menu-button"
          onClick={() => setMobileMenu(!mobileMenu)}
          aria-label="Toggle navigation"
        >
          {mobileMenu ? <X /> : <Menu />}
        </button>
      </header>

      <main>
        <section className="hero" id="home">
          <div className="hero-overlay" />

          <div className="hero-content">
            <div className="live-label">
              <span className="live-dot" />
              THE LIGHTS ARE ON. THE AUCTION BEGINS.
            </div>

            <h1 className="hero-welcome-title">
              WELCOME TO
              <br />
              <span>ILL AUCTION.</span>
            </h1>

            <p className="hero-description">
              THE BATTLE FOR THE BEST XI.
              <br />
              Ten franchises. World-class players. Intelligent AI rivals.
              One stage. One champion.
            </p>

            <div className="hero-actions">
              <button className="primary-button" onClick={openRoom}>
                START YOUR AUCTION <ArrowRight size={18} />
              </button>
              <button className="secondary-button" onClick={() => scrollTo('features')}>
                DISCOVER THE GAME
              </button>
              <button className="secondary-button" onClick={resumeExistingRoom}>
                RESUME AUCTION
              </button>
              <button className="secondary-button" onClick={() => {
                setSelectedTeam(null)
                setRoomError('')
                setRoomCodeInput('')
                setRoomStep('join')
              }}>
                JOIN MULTIPLAYER
              </button>
              <button className="secondary-button" onClick={() => scrollTo('rules')}>
                HOW TO PLAY
              </button>
            </div>

            <div className="hero-bottom">
              <div className="hero-stat">
                <strong>10</strong>
                <span>FRANCHISES</span>
              </div>
              <div className="hero-stat-divider" />
              <div className="hero-stat">
                <strong>120<span className="small-unit">CR</span></strong>
                <span>TEAM PURSE</span>
              </div>
              <div className="hero-stat-divider" />
              <div className="hero-stat">
                <strong>15<span className="small-unit">SEC</span></strong>
                <span>BID TIMER</span>
              </div>
            </div>
          </div>

          <div className="hero-side-label">
            <span>ILL AUCTION</span>
            <span>SEASON 2026</span>
          </div>

          <div className="hero-bottom-fade" />
        </section>

        <section className="ticker">
          <div className="ticker-track">
            {[1, 2, 3, 4].map((item) => (
              <div className="ticker-item" key={item}>
                <CircleDot size={13} />
                <span>THE AUCTION BATTLE BEGINS</span>
                <span className="ticker-star">✦</span>
                <span>BUILD YOUR BEST XI</span>
                <span className="ticker-star">✦</span>
              </div>
            ))}
          </div>
        </section>

        <section className="overview-section">
          <div className="section-heading">
            <span className="eyebrow">THE ARENA IS YOURS</span>
            <h2>EVERY BID. <span>EVERY DECISION.</span></h2>
            <p>
              Step into a competitive cricket auction where strategy,
              intelligence and team building decide your destiny.
            </p>
          </div>

          <div className="overview-grid">
            <div className="overview-card">
              <Users />
              <strong>10</strong>
              <span>FRANCHISES</span>
            </div>
            <div className="overview-card">
              <Trophy />
              <strong>50+</strong>
              <span>MARQUEE PLAYERS</span>
            </div>
            <div className="overview-card">
              <Wallet />
              <strong>₹120 CR</strong>
              <span>STARTING PURSE</span>
            </div>
            <div className="overview-card">
              <Globe />
              <strong>LIVE</strong>
              <span>MULTIPLAYER BATTLES</span>
            </div>
          </div>
        </section>

        <section className="franchises-section" id="franchises">
          <div className="section-heading franchise-heading">
            <span className="eyebrow">CHOOSE YOUR LEGACY</span>
            <h2>THE <span>10 FRANCHISES</span></h2>
            <p>
              Ten teams. One auction. Select your franchise and prepare
              to build a championship-winning squad.
            </p>
          </div>

          <div className="team-grid">
            {teams.map((team, index) => (
              <button
                className="team-card"
                key={team.short}
                style={{ '--team-color': team.color }}
                onClick={() => {
                  setSelectedTeam(team)
                  setRoomStep('mode')
                }}
                type="button"
              >
                <div className="team-number">0{index + 1}</div>
                <div className="team-emblem">{team.short}</div>
                <div className="team-info">
                  <span className="team-city">{team.city}</span>
                  <h3>{team.name}</h3>
                  <span className="team-status">
                    <span /> FRANCHISE
                  </span>
                </div>
                <ChevronRight className="team-arrow" size={21} />
              </button>
            ))}
          </div>
        </section>

        <section className="features-section" id="features">
          <div className="section-heading">
            <span className="eyebrow">MORE THAN AN AUCTION</span>
            <h2>THE GAME <span>CHANGES HERE.</span></h2>
            <p>
              Every feature is designed to make your auction experience
              competitive, strategic and unforgettable.
            </p>
          </div>

          <div className="features-grid">
            {features.map((feature, index) => {
              const Icon = feature.icon

              return (
                <div className="feature-card" key={feature.title}>
                  <div className="feature-number">0{index + 1}</div>
                  <div className="feature-icon">
                    <Icon size={25} />
                  </div>
                  <h3>{feature.title}</h3>
                  <p>{feature.description}</p>
                </div>
              )
            })}
          </div>
        </section>

        <section className="rules-section" id="rules">
          <div className="rules-content">
            <span className="eyebrow">THE BATTLE HAS RULES</span>
            <h2>STRATEGY WINS <span>AUCTIONS.</span></h2>
            <p>
              Manage your purse, build your squad, use your RTM cards
              wisely and create the ultimate playing XI.
            </p>
          </div>

          <div className="rules-grid">
            <div><strong>₹120 CR</strong><span>TEAM PURSE</span></div>
            <div><strong>18</strong><span>SQUAD SIZE</span></div>
            <div><strong>02</strong><span>RTM CARDS</span></div>
            <div><strong>04</strong><span>OVERSEAS IN XI</span></div>
          </div>
        </section>

        <section className="closing-section">
          <Crown size={32} />
          <span className="eyebrow">YOUR TEAM. YOUR STRATEGY. YOUR LEGACY.</span>
          <h2>READY TO RULE <span>THE AUCTION?</span></h2>
          <button className="primary-button" onClick={openRoom}>
            START YOUR AUCTION <ArrowRight size={18} />
          </button>
        </section>
      </main>

      <footer className="footer">
        <a href="#home" className="footer-brand">ILL <span>AUCTION</span></a>
        <p>THE BATTLE FOR THE BEST XI.</p>
        <span className="footer-copy">© 2026 ILL AUCTION. INDEPENDENT CRICKET SIMULATOR.</span>
      </footer>

      {roomStep && (
        <div className={roomStep === 'live' ? 'modal-backdrop live-auction-backdrop' : 'modal-backdrop'} onClick={closeRoom}>
          <div className={roomStep === 'live' ? 'auction-modal live-auction-modal' : 'auction-modal'} onClick={(event) => event.stopPropagation()}>
            <button className="modal-close" onClick={closeRoom} aria-label="Close">
              <X size={21} />
            </button>

            {roomStep !== 'mode' && roomStep !== 'launch' && (
              <button
                className="modal-back-link"
                onClick={() => {
                  if (roomStep === 'quick' || roomStep === 'create' || roomStep === 'join') {
                    setRoomStep('mode')
                  } else if (roomStep === 'created') {
                    setRoomStep('create')
                  } else if (roomStep === 'franchise') {
                    setRoomStep(auctionMode === 'quick' ? 'quick' : auctionMode === 'join' ? 'join' : 'created')
                  } else if (roomStep === 'confirm') {
                    setRoomStep('franchise')
                  }
                }}
              >
                <ArrowLeft size={15} /> BACK
              </button>
            )}

            {roomError && (
              <p role="alert" style={{
                color: '#ff8585',
                background: 'rgba(255,80,80,.09)',
                border: '1px solid rgba(255,100,100,.25)',
                padding: '12px',
                fontSize: '11px',
                lineHeight: 1.6,
                margin: '12px 0'
              }}>
                {roomError}
              </p>
            )}

            {roomStep === 'mode' && (
              <>
                <div className="modal-icon"><Swords size={30} /></div>
                <span className="eyebrow">WELCOME TO THE ARENA</span>
                <h2>HOW DO YOU WANT TO PLAY?</h2>
                <p className="modal-description">
                  Start an auction with AI rivals or compete with your friends.
                </p>

                {selectedTeam && (
                  <p className="modal-note">
                    Selected franchise: <strong>{selectedTeam.name}</strong>
                  </p>
                )}

                <div className="mode-options">
                  <button className="mode-option" onClick={() => chooseMode('quick')}>
                    <div className="mode-option-icon"><Bot size={24} /></div>
                    <div>
                      <strong>QUICK AUCTION</strong>
                      <span>Play immediately with AI-controlled franchises. No room code needed.</span>
                    </div>
                    <ChevronRight />
                  </button>

                  <button className="mode-option" onClick={() => chooseMode('create')}>
                    <div className="mode-option-icon"><Plus size={24} /></div>
                    <div>
                      <strong>CREATE PRIVATE ROOM</strong>
                      <span>Set your manager limit and invite friends using a room code.</span>
                    </div>
                    <ChevronRight />
                  </button>

                  <button className="mode-option" onClick={() => chooseMode('join')}>
                    <div className="mode-option-icon"><LogIn size={24} /></div>
                    <div>
                      <strong>JOIN PRIVATE ROOM</strong>
                      <span>Enter a room code shared by your auction host.</span>
                    </div>
                    <ChevronRight />
                  </button>
                </div>
              </>
            )}

            {roomStep === 'quick' && (
              <>
                <div className="modal-icon"><Bot size={30} /></div>
                <span className="eyebrow">SINGLE-PLAYER AUCTION</span>
                <h2>QUICK AUCTION</h2>
                <p className="modal-description">
                  Choose how many human managers will participate. AI will manage all remaining franchises.
                </p>

                <label className="room-label" htmlFor="quick-managers">
                  NUMBER OF HUMAN MANAGERS
                </label>
                <select
                  id="quick-managers"
                  className="room-input"
                  value={managerCount}
                  onChange={(event) => setManagerCount(Number(event.target.value))}
                >
                  {Array.from({ length: 9 }, (_, index) => index + 1).map((number) => (
                    <option key={number} value={number}>
                      {number} {number === 1 ? 'Manager' : 'Managers'}
                    </option>
                  ))}
                </select>

                <div className="manager-summary">
                  <div><UsersRound /><strong>{humanManagers}</strong><span>HUMAN MANAGERS</span></div>
                  <div><Bot /><strong>{aiManagers}</strong><span>AI FRANCHISES</span></div>
                </div>

                <p className="modal-note">
                  All 10 franchises will participate. At least one franchise will be AI-controlled.
                </p>

                <button className="modal-primary" onClick={continueToFranchises} disabled={isLoading}>
                  <ArrowRight size={18} /> CONTINUE TO FRANCHISE SELECTION
                </button>
              </>
            )}

            {roomStep === 'create' && (
              <>
                <div className="modal-icon"><UsersRound size={30} /></div>
                <span className="eyebrow">PLAY WITH YOUR FRIENDS</span>
                <h2>CREATE PRIVATE ROOM</h2>
                <p className="modal-description">
                  Choose the total number of human managers for your private auction.
                </p>

                <label className="room-label" htmlFor="private-managers">
                  TOTAL HUMAN MANAGERS
                </label>
                <select
                  id="private-managers"
                  className="room-input"
                  value={managerCount}
                  onChange={(event) => setManagerCount(Number(event.target.value))}
                >
                  {Array.from({ length: 8 }, (_, index) => index + 2).map((number) => (
                    <option key={number} value={number}>
                      {number} Managers
                    </option>
                  ))}
                </select>

                <div className="room-info">
                  <div><Wallet size={17} /><span>₹120 Crore starting purse per team</span></div>
                  <div><Clock3 size={17} /><span>15-second bidding timer</span></div>
                  <div><UsersRound size={17} /><span>{managerCount} human managers + {10 - managerCount} AI franchises</span></div>
                </div>

                <button className="modal-primary" onClick={createDemoRoom} disabled={isLoading}>
                  {isLoading ? "CREATING ROOM..." : "CREATE ROOM"}
                </button>
                <p className="modal-note">
                  A real private auction room will be created and registered by the server.
                </p>
              </>
            )}

            {roomStep === 'created' && (
              <>
                <div className="modal-icon"><Check size={30} /></div>
                <span className="eyebrow">ROOM SETUP</span>
                <h2>YOUR ROOM CODE</h2>
                <p className="modal-description">
                  Share this room code with your friends to invite them.
                </p>

                <div className="room-code-display">
                  <strong>{generatedCode}</strong>
                  <button onClick={copyRoomCode} aria-label="Copy room code">
                    {copied ? <Check size={19} /> : <Copy size={19} />}
                  </button>
                </div>
                <p className="modal-note">
                  {copied ? 'Code copied.' : 'This room is registered with the auction server.'}
                </p>

                <div className="manager-summary">
                  <div><UsersRound /><strong>{managerCount}</strong><span>HUMAN MANAGERS</span></div>
                  <div><Bot /><strong>{aiManagers}</strong><span>AI FRANCHISES</span></div>
                </div>

                <button className="modal-primary" onClick={continueToFranchises}>
                  <ArrowRight size={18} /> SELECT YOUR FRANCHISE
                </button>
              </>
            )}

            {roomStep === 'join' && (
              <>
                <div className="modal-icon"><LogIn size={30} /></div>
                <span className="eyebrow">ENTER THE ARENA</span>
                <h2>JOIN PRIVATE ROOM</h2>
                <p className="modal-description">
                  Enter the room code shared by your auction host.
                </p>

                <label className="room-label" htmlFor="room-code">
                  AUCTION ROOM CODE
                </label>
                <input
                  id="room-code"
                  className="room-input"
                  placeholder="Enter room code"
                  value={roomCodeInput}
                  onChange={(event) => setRoomCodeInput(event.target.value.toUpperCase())}
                  maxLength={12}
                />

                <button
                  className="modal-primary"
                  disabled={!roomCodeInput.trim() || isLoading}
                  onClick={continueToFranchises}
                >
                  <LogIn size={18} /> {isLoading ? "CHECKING ROOM..." : "CONTINUE"}
                </button>
                <p className="modal-note">
                  The server will verify the room and available manager seats.
                </p>
              </>
            )}

            {roomStep === 'franchise' && (
              <>
                <div className="modal-icon"><Trophy size={30} /></div>
                <span className="eyebrow">YOUR TEAM. YOUR LEGACY.</span>
                <h2>SELECT YOUR FRANCHISE</h2>
                <p className="modal-description">
                  Choose one of the 10 franchises to manage in this auction.
                </p>

                <div className="team-grid modal-team-grid">
                  {teams.map((team) => (
                    <button
                      key={team.short}
                      className="team-card"
                      style={{ '--team-color': team.color }}
                      onClick={() => selectFranchise(team)}
                    >
                      <div className="team-emblem">{team.short}</div>
                      <div className="team-info">
                        <span className="team-city">{team.city}</span>
                        <h3>{team.name}</h3>
                      </div>
                      <ChevronRight className="team-arrow" size={18} />
                    </button>
                  ))}
                </div>
              </>
            )}

            {roomStep === 'confirm' && selectedTeam && (
              <>
                <div className="modal-icon" style={{ '--team-color': selectedTeam.color }}>
                  <Trophy size={30} />
                </div>
                <span className="eyebrow">FRANCHISE CONFIRMED</span>
                <h2>{selectedTeam.name}</h2>
                <p className="modal-description">
                  You are choosing to manage {selectedTeam.short}.
                </p>

                <div className="room-info">
                  <div><Wallet size={17} /><span>₹120 Crore starting purse</span></div>
                  <div><Clock3 size={17} /><span>15-second bidding timer</span></div>
                  {auctionMode !== 'join' && (
                    <div><UsersRound size={17} /><span>{humanManagers} human managers + {aiManagers} AI franchises</span></div>
                  )}
                  {auctionMode === 'join' && (
                    <div><LogIn size={17} /><span>Room code: {roomCodeInput}</span></div>
                  )}
                  {auctionMode === 'create' && (
                    <div><Check size={17} /><span>Room code: {generatedCode}</span></div>
                  )}
                  {auctionMode === 'quick' && (
                    <div><Bot size={17} /><span>Quick auction with AI rivals</span></div>
                  )}
                </div>

                <label className="room-label" htmlFor="manager-display-name">
                  YOUR DISPLAY NAME
                </label>
                <input
                  id="manager-display-name"
                  className="room-input"
                  value={displayName}
                  onChange={(event) => setDisplayName(event.target.value)}
                  maxLength={40}
                  placeholder="Enter your name"
                />

                <button
                  className="modal-primary"
                  onClick={joinSelectedFranchise}
                  disabled={isLoading || !displayName.trim()}
                >
                  <Gavel size={18} /> {isLoading ? "JOINING FRANCHISE..." : "CONFIRM FRANCHISE"}
                </button>
                <p className="modal-note">
                  Check your franchise before proceeding.
                </p>
              </>
            )}

            {roomStep === 'live' && (
              <section className="live-auction-arena">
                {soldAnnouncement && (
                  <div className="arena-sold-announcement" role="status">
                    <div className="arena-sold-hammer" aria-hidden="true"><Gavel size={48} /></div>
                    <div className="arena-sold-copy">
                      <span>THE HAMMER HAS COME DOWN</span>
                      <div className="arena-sold-stamp">SOLD!</div>
                      <strong>{soldAnnouncement.playerName}</strong>
                      <b className="arena-sold-destination">WELCOME TO {soldAnnouncement.winningTeamName || soldAnnouncement.winningTeam}</b>
                      <small>WINNING BID</small>
                      <div className="arena-sold-price">₹{Number(soldAnnouncement.purchasePrice || 0).toFixed(2)} <span>CR</span></div>
                      <p className="arena-sold-audience">Another signing secured. The battle for the best XI continues.</p>
                    </div>
                    {soldAnnouncement.photoUrl && <img src={soldAnnouncement.photoUrl} alt="" />}
                    <button type="button" aria-label="Dismiss sale announcement" onClick={() => setSoldAnnouncement(null)}><X size={18} /></button>
                  </div>
                )}
                <header className="arena-header">
                  <div className="arena-brand">
                    <span className="arena-brand-mark">ILL</span>
                    <span>AUCTION</span>
                    <small>THE BATTLE FOR THE BEST XI.</small>
                  </div>
                  <div className="arena-room">
                    <span className="arena-live-indicator"><i /> LIVE AUCTION</span>
                    <span>ROOM {liveData?.roomCode || localStorage.getItem('illAuctionRoomCode')}</span>
                  </div>
                  <div className="arena-header-actions">
                    {String(liveData?.status).toUpperCase() === 'PAUSED' ? (
                      <button className="arena-resume" onClick={resumeAuction} disabled={auctionControlBusy}>
                        <Clock3 size={15} /> RESUME AUCTION
                      </button>
                    ) : (
                      <button className="arena-resume" onClick={pauseAuction} disabled={auctionControlBusy || liveData?.status !== 'LIVE'}>
                        <Clock3 size={15} /> TAKE A BREAK
                      </button>
                    )}
                    <button className="secondary-button" onClick={simulateAllAuction} disabled={auctionControlBusy || liveData?.status !== 'LIVE' || liveData?.autoSimulate === true}>
                      {liveData?.autoSimulate === true ? 'SIMULATING ALL' : 'SIMULATE ALL'}
                    </button>
                    <button className="secondary-button" onClick={skipCurrentPlayer} disabled={auctionControlBusy || !activeLot || liveData?.status !== 'LIVE'}>
                      SKIP PLAYER
                    </button>
                    <button className="arena-exit" onClick={exitToLobby}><ArrowLeft size={16} /> EXIT TO LOBBY</button>
                  </div>
                </header>

                <div className="arena-scorebar">
                  <div><span>AUCTION STATUS</span><strong>{liveData?.status || 'CONNECTING'}</strong></div>
                  <div><span>PLAYERS SOLD</span><strong>{liveData?.soldCount ?? 0}</strong></div>
                  <div><span>UNSOLD</span><strong>{liveData?.unsoldCount ?? 0}</strong></div>
                  <div><span>LOT NUMBER</span><strong>{activeLot ? `#${activeLot.lotNumber}` : '—'}</strong></div>
                </div>

                {liveData?.activeSet && (
                  <div className="arena-set-status">
                    <strong>ACTIVE SET</strong>
                    <span>{String(liveData.activeSet.round || '').replaceAll('_', ' ')}</span>
                    <span>{String(liveData.activeSet.category || '').replaceAll('_', ' ')}</span>
                    <span>SET {liveData.activeSet.setNumber}</span>
                    <span>{liveData.activeSet.participationMode === 'PARTICIPATE' ? 'YOU CAN BID' : 'SIMULATION · YOUR TEAM SITTING OUT'}</span>
                  </div>
                )}

                {activeLot ? (
                  <div className="arena-main">
                    <section className="arena-player-stage">
                      <div className="arena-stage-heading">
                        <span>NOW ON THE AUCTION BLOCK</span>
                        <span>LOT {String(activeLot.lotNumber).padStart(3, '0')}</span>
                      </div>

                      <div className="arena-player-card">
                        <div className="arena-player-watermark">ILL</div>
                        <div className="arena-player-role-badge" title={String(activeLot.primaryRole || 'Player role').replaceAll('_', ' ')}>
                          {String(activeLot.primaryRole || '').toUpperCase().includes('BAT') ? <Trophy size={19} /> :
                           String(activeLot.primaryRole || '').toUpperCase().includes('ALL') ? <Users size={19} /> :
                           String(activeLot.primaryRole || '').toUpperCase().includes('KEEP') ? <ShieldCheck size={19} /> :
                           <CircleDot size={19} />}
                          <span>{String(activeLot.primaryRole || 'PLAYER').replaceAll('_', ' ')}</span>
                        </div>
                        <div className="arena-player-art">
                          <span className="arena-player-fallback">🏏</span>
                          {activeLot.photoUrl && (
                            <img
                              src={activeLot.photoUrl}
                              alt={activeLot.playerName}
                              onError={(event) => { event.currentTarget.style.display = 'none' }}
                            />
                          )}
                        </div>
                        <div className="arena-player-details">
                          <span className="arena-player-kicker">THE NEXT BIG SIGNING</span>
                          <h1>{activeLot.playerName}</h1>
                          <div className="arena-player-tags">
                            <span>{activeLot.country || 'PLAYER'}</span>
                            {activeLot.internationalStatus === 'OVERSEAS' && (
                              <span className="arena-overseas-tag"><Plane size={13} /> OVERSEAS</span>
                            )}
                          </div>
                        </div>
                        <div className="arena-player-base">
                          <span>BASE PRICE</span>
                          <strong>₹{Number(activeLot.basePrice || 0).toFixed(2)} <small>CR</small></strong>
                        </div>
                      </div>

                      <div className="arena-bidding-floor">
                        <div className="arena-current-bid">
                          <span>CURRENT HIGHEST BID</span>
                          <strong>₹{currentBidAmount.toFixed(2)} <small>CR</small></strong>
                          <p>{leadingFranchise
                            ? `LEADING: ${leadingFranchise.franchise} ${leadingFranchise.humanControlled ? '· YOUR TEAM' : '· AI FRANCHISE'}`
                            : 'NO BIDS YET · OPENING PRICE'}</p>
                        </div>
                        <div className={`arena-countdown ${secondsRemaining <= 5 ? 'urgent' : ''}`}>
                          <span>TIME LEFT</span>
                          <strong>{String(secondsRemaining).padStart(2, '0')}<small>s</small></strong>
                          <div className="arena-countdown-track"><i style={{ width: `${Math.max(0, Math.min(100, secondsRemaining / (Number(liveData?.bidTimerSeconds) || 15) * 100))}%` }} /></div>
                        </div>
                      </div>

                      <div className="arena-action-row">
                        <button className="arena-bid-button" onClick={submitLiveBid} disabled={bidSubmitting || Boolean(humanFranchise?.managerSubmitted) || secondsRemaining <= 0 || liveData?.status !== 'LIVE' || liveData?.activeSet?.participationMode === 'SIMULATE'}>
                          <Gavel size={22} />
                          <span>{humanFranchise?.managerSubmitted ? 'AI MANAGING YOUR TEAM' : bidSubmitting ? 'PLACING YOUR BID…' : 'PLACE NEXT BID'}</span>
                          <strong>₹{(currentBidAmount + (currentBidAmount < 1 ? 0.05 : currentBidAmount < 2 ? 0.10 : currentBidAmount < 5 ? 0.20 : 0.25)).toFixed(2)} CR</strong>
                        </button>
                        <div className="arena-bid-note">Your bid is submitted to the live auction. The timer resets when a bid is accepted.</div>
                      </div>
                      {liveError && <p className="arena-error" role="alert">{liveError}</p>}
                    </section>

                    <aside className="arena-side-panel">
                      <div className="arena-panel-heading">
                        <div><span>THE CONTEST</span><h3>FRANCHISE BOARD</h3></div>
                        <span className="arena-team-count">10 TEAMS</span>
                      </div>
                      <div className="arena-franchise-list">
                        {(liveData?.franchises || []).map((team, index) => {
                          const isLeading = String(team.roomFranchiseId) === String(activeLot.leadingRoomFranchiseId)
                          return (
                            <div className={`arena-franchise ${team.humanControlled ? 'your-franchise' : ''} ${isLeading ? 'is-leading' : ''}`} key={team.roomFranchiseId || index}>
                              <div className="arena-franchise-rank">{String(index + 1).padStart(2, '0')}</div>
                              <div className="arena-franchise-name">
                                <strong>{team.franchise}</strong>
                                <span>{team.humanControlled ? 'YOUR TEAM' : 'AI MANAGER'}{isLeading ? ' · LEADING' : ''}</span>
                              </div>
                              <div className="arena-franchise-purse">
                                <strong>₹{Number(team.remainingPurse || 0).toFixed(2)}</strong>
                                <span>{team.squadCount || 0}/18 PLAYERS</span>
                              </div>
                            </div>
                          )
                        })}
                      </div>
                      <div className="arena-side-footer">
                        <span>RTM CARDS REMAINING</span>
                        <strong>{(liveData?.franchises || []).reduce((sum, team) => sum + Number(team.remainingRtmCards || 0), 0)}</strong>
                      </div>
                    </aside>
                  </div>
                ) : inIntermission ? (
                  <div className="arena-waiting arena-broadcast-intermission">
                    <div className="arena-intermission-mark"><Gavel size={42} /></div>
                    <span>ILL AUCTION · THE BATTLE FOR THE BEST XI</span>
                    <h2>THE AUCTION CONTINUES</h2>
                    <p>Our auctioneer is preparing the next player. Stay tuned.</p>
                    <div className="arena-intermission-track"><i /></div>
                    <small>NEXT NOMINATION READY</small>
                    <button
                      type="button"
                      className="arena-next-player-button"
                      onClick={nextPlayer}
                      disabled={auctionControlBusy || gapSecondsRemaining > 0}
                    >
                      <Gavel size={19} />
                      {auctionControlBusy ? 'PREPARING PLAYER...' :
                        gapSecondsRemaining > 0 ? `READY IN ${gapSecondsRemaining}s` : 'NEXT PLAYER'}
                    </button>
                  </div>
                ) : liveData?.nextSet ? (
                  <div className="arena-set-choice">
                    <div className="arena-waiting-icon"><Gavel size={36} /></div>
                    <span className="eyebrow">NEXT AUCTION SET</span>
                    <h2>{String(liveData.nextSet.round || 'AUCTION ROUND').replaceAll('_', ' ')}</h2>
                    <h3>{String(liveData.nextSet.category || 'PLAYER CATEGORY').replaceAll('_', ' ')}</h3>
                    <p>
                      SET {liveData.nextSet.setNumber ?? '—'}
                      {liveData.nextSet.playerCount != null
                        ? ` · ${liveData.nextSet.playerCount} PLAYERS`
                        : ''}
                    </p>
                    <p>Review every player before choosing your franchise's participation.</p>

                    <div className="arena-set-player-grid">
                      {(liveData.nextSet.players || []).map((player, index) => (
                        <article className="arena-set-player-card" key={`${player.lotNumber}-${player.playerName}`}>
                          <div className="arena-set-player-top">
                            <span>LOT {player.lotNumber ?? index + 1}</span>
                            <span>{player.playerCategory || 'PLAYER'}</span>
                          </div>
                          <h3>{player.playerName || 'Unknown Player'}</h3>
                          <div className="arena-set-player-meta">
                            <span>{player.primaryRole || 'Role unavailable'}</span>
                            <span>{player.country || 'Country unavailable'}</span>
                          </div>
                          <div className="arena-set-player-bottom">
                            <span>{player.auctionGroup || 'AUCTION POOL'}</span>
                            <strong>
                              {player.basePrice != null
                                ? `₹${Number(player.basePrice).toFixed(2)} Cr`
                                : 'Price unavailable'}
                            </strong>
                          </div>
                        </article>
                      ))}
                    </div>

                    <div className="arena-set-actions">
                      <button
                        className="arena-bid-button"
                        onClick={() => selectAuctionSet('PARTICIPATE')}
                        disabled={setSelectionBusy}
                      >
                        <Gavel size={20} />
                        <span>PARTICIPATE</span>
                        <strong>YOUR TEAM CAN BID</strong>
                      </button>
                      <button
                        className="secondary-button"
                        onClick={() => selectAuctionSet('SIMULATE')}
                        disabled={setSelectionBusy}
                      >
                        <Bot size={20} />
                        SIMULATE THIS SET
                      </button>
                    </div>

                    {setSelectionBusy && <p>PREPARING THE SET...</p>}
                    {setSelectionError && <p className="arena-error" role="alert">{setSelectionError}</p>}
                    {liveError && <p className="arena-error" role="alert">{liveError}</p>}
                  </div>
                ) : (
                  <div className="arena-waiting">
                    <div className="arena-waiting-icon"><Gavel size={36} /></div>
                    <span>THE AUCTION FLOOR</span>
                    <h2>{String(liveData?.status).toUpperCase() === 'COMPLETED' ? 'AUCTION COMPLETED' : 'WAITING FOR THE NEXT PLAYER'}</h2>
                    <p>{String(liveData?.status).toUpperCase() === 'COMPLETED' ? 'All available auction rounds have finished.' : 'The auctioneer is preparing the next nomination.'}</p>
                    {liveError && <p className="arena-error">{liveError}</p>}
                  </div>
                )}

                <section className="arena-management">
                  <div className="arena-management-tabs">
                    <button className={arenaPanel === 'MY_SQUAD' ? 'active' : ''} onClick={() => setArenaPanel('MY_SQUAD')}>MY SQUAD</button>
                    <button className={arenaPanel === 'ALL_SQUADS' ? 'active' : ''} onClick={() => setArenaPanel('ALL_SQUADS')}>ALL 10 TEAMS</button>
                    <button className={arenaPanel === 'SOLD_HISTORY' ? 'active' : ''} onClick={() => setArenaPanel('SOLD_HISTORY')}>SOLD HISTORY ({liveData?.soldPlayers?.length || 0})</button>
                  </div>

                  {arenaPanel === 'MY_SQUAD' && (
                    <div className="arena-management-content">
                      <div className="arena-management-heading">
                        <div><span>YOUR FRANCHISE</span><h2>{humanFranchise?.name || humanFranchise?.franchise || 'YOUR TEAM'}</h2></div>
                        <strong>{humanFranchise?.squadCount || 0}/18 PLAYERS</strong>
                      </div>
                      {humanFranchise?.managerSubmitted ? (
                        <div className="arena-submit-status">AI MANAGING YOUR TEAM · SQUAD SUBMITTED</div>
                      ) : Number(humanFranchise?.squadCount || 0) >= 18 ? (
                        <button className="arena-submit-squad" onClick={submitMySquad} disabled={auctionControlBusy || liveData?.status !== 'LIVE'}>
                          {auctionControlBusy ? 'SUBMITTING…' : 'SUBMIT SQUAD · HAND OVER TO AI'}
                        </button>
                      ) : null}
                      <div className="arena-my-metrics">
                        <div><span>STARTING PURSE</span><strong>₹120.00 Cr</strong></div>
                        <div><span>SPENT PURSE</span><strong>₹{mySquad.reduce((sum, p) => sum + Number(p.purchasePrice || 0), 0).toFixed(2)} Cr</strong></div>
                        <div><span>REMAINING PURSE</span><strong>₹{Number(humanFranchise?.remainingPurse || 0).toFixed(2)} Cr</strong></div>
                        <div><span>OVERSEAS PLAYERS</span><strong>{humanFranchise?.overseasCount || 0}/8</strong></div>
                        <div><span>RTM CARDS</span><strong>{humanFranchise?.remainingRtmCards ?? 0}</strong></div>
                        <div><span>SQUAD SLOTS LEFT</span><strong>{Math.max(0, 18 - Number(humanFranchise?.squadCount || 0))}</strong></div>
                      </div>
                      <section className="arena-role-gaps">
                        <div className="arena-role-heading"><strong>SQUAD COMPOSITION & ROLE GAPS</strong></div>
                        <div className="arena-role-gap-grid">
                          {[
                            ['BATTERS', 'BATTER'],
                            ['ALL-ROUNDERS', 'ALL_ROUNDER'],
                            ['WICKETKEEPERS', 'WICKETKEEPER'],
                            ['BOWLERS', 'BOWLER']
                          ].map(([label, role]) => {
                            const count = mySquad.filter(p => String(p.role || '').toUpperCase() === role).length
                            return <div key={role}><span>{label}</span><strong>{count}</strong><small>{count === 0 ? 'NEEDS PLAYERS' : 'IN SQUAD'}</small></div>
                          })}
                        </div>
                      </section>
                      {renderSquadGroups(humanFranchise?.squad || [])}

                      <section className="arena-xi-builder">
                        <div className="arena-role-heading">
                          <strong>PLAYING XI BUILDER</strong>
                          <span>{playingXI.length}/11 SELECTED · {xiOverseasCount}/4 OVERSEAS</span>
                        </div>
                        <p className="arena-xi-help">Choose 11 players from your squad. Select a captain and a wicketkeeper to complete your XI.</p>
                        <div className="arena-xi-player-list">
                          {mySquad.map(player => {
                            const id = String(player.playerId)
                            const checked = playingXI.includes(id)
                            const blocked = !checked && (playingXI.length >= 11 || (player.overseas && xiOverseasCount >= 4))
                            return (
                              <label className="arena-xi-player" key={id}>
                                <input type="checkbox" checked={checked} disabled={blocked} onChange={() => toggleXIPlayer(player)} />
                                <span><strong>{player.playerName}</strong><small>{player.role} · {player.country}</small></span>
                                {player.overseas && <em>OVERSEAS</em>}
                              </label>
                            )
                          })}
                          {!mySquad.length && <p className="arena-empty">Buy players to start building your Playing XI.</p>}
                        </div>
                        <div className="arena-xi-selectors">
                          <label>CAPTAIN
                            <select value={xiCaptain} onChange={e => setXiCaptain(e.target.value)}>
                              <option value="">Choose captain</option>
                              {selectedXIPlayers.map(p => <option key={p.playerId} value={String(p.playerId)}>{p.playerName}</option>)}
                            </select>
                          </label>
                          <label>WICKETKEEPER
                            <select value={xiWicketkeeper} onChange={e => setXiWicketkeeper(e.target.value)}>
                              <option value="">Choose wicketkeeper</option>
                              {selectedXIPlayers.filter(p => String(p.role).toUpperCase() === 'WICKETKEEPER').map(p => <option key={p.playerId} value={String(p.playerId)}>{p.playerName}</option>)}
                            </select>
                          </label>
                        </div>
                        <p className="arena-xi-status">
                          {playingXI.length === 11 && xiCaptain && xiWicketkeeper
                            ? 'Playing XI complete.'
                            : 'Complete all selections: 11 players, captain and wicketkeeper.'}
                        </p>
                      </section>
                    </div>
                  )}

                  {arenaPanel === 'ALL_SQUADS' && (
                    <div className="arena-management-content">
                      <div className="arena-management-heading"><div><span>FRANCHISE MANAGEMENT</span><h2>ALL TEAM SQUADS</h2></div><strong>10 FRANCHISES</strong></div>
                      <section className="arena-team-comparison">
                        <div className="arena-role-heading"><strong>FRANCHISE COMPARISON</strong><span>LIVE AUCTION METRICS</span></div>
                        <div className="arena-comparison-scroll">
                          <table className="arena-comparison-table">
                            <thead><tr><th>TEAM</th><th>SQUAD</th><th>SPENT</th><th>REMAINING</th><th>OVERSEAS</th><th>BAT</th><th>AR</th><th>WK</th><th>BOWL</th></tr></thead>
                            <tbody>
                              {(liveData?.franchises || []).map(team => {
                                const squad = team.squad || []
                                const spent = squad.reduce((sum, player) => sum + Number(player.purchasePrice || 0), 0)
                                const countRole = role => squad.filter(player => String(player.role || '').toUpperCase() === role).length
                                return (
                                  <tr key={team.roomFranchiseId}>
                                    <td><strong>{team.franchise}</strong></td>
                                    <td>{team.squadCount || 0}/18</td>
                                    <td>₹{spent.toFixed(1)}</td>
                                    <td>₹{Number(team.remainingPurse || 0).toFixed(1)}</td>
                                    <td>{team.overseasCount || 0}/8</td>
                                    <td>{countRole('BATTER')}</td>
                                    <td>{countRole('ALL_ROUNDER')}</td>
                                    <td>{countRole('WICKETKEEPER')}</td>
                                    <td>{countRole('BOWLER')}</td>
                                  </tr>
                                )
                              })}
                            </tbody>
                          </table>
                        </div>
                      </section>
                      <div className="arena-team-selector">
                        {(liveData?.franchises || []).map(team => (
                          <button key={team.roomFranchiseId} className={String(activeSquadTeam?.roomFranchiseId) === String(team.roomFranchiseId) ? 'active' : ''} onClick={() => setSelectedSquadTeamId(team.roomFranchiseId)}>
                            <strong>{team.franchise}</strong><span>{team.squadCount || 0}/18</span>
                          </button>
                        ))}
                      </div>
                      {activeSquadTeam && (
                        <>
                          <div className="arena-management-heading arena-selected-team-heading">
                            <div><span>SELECTED FRANCHISE</span><h2>{activeSquadTeam.name || activeSquadTeam.franchise}</h2></div>
                            <strong>₹{Number(activeSquadTeam.remainingPurse || 0).toFixed(2)} Cr LEFT</strong>
                          </div>
                          {renderSquadGroups(activeSquadTeam.squad || [])}
                        </>
                      )}
                    </div>
                  )}

                  {arenaPanel === 'SOLD_HISTORY' && (
                    <div className="arena-management-content">
                      <div className="arena-management-heading"><div><span>COMPLETED SALES</span><h2>SOLD PLAYER HISTORY</h2></div><strong>{liveData?.soldPlayers?.length || 0} SOLD</strong></div>
                      <div className="arena-sold-list">
                        {(liveData?.soldPlayers || []).slice().reverse().map((player, index) => (
                          <article className="arena-sold-row" key={`${player.lotNumber}-${index}`}>
                            <span className="arena-sold-lot">LOT {player.lotNumber}</span>
                            <div><strong>{player.playerName}</strong><span>{player.role || 'PLAYER'} · {player.country || ''}</span></div>
                            <div className="arena-sold-winner"><strong>{player.winningTeam}</strong><span>{player.winningTeamName}</span></div>
                            <strong className="arena-sold-price">₹{Number(player.purchasePrice || 0).toFixed(2)} Cr</strong>
                          </article>
                        ))}
                        {!liveData?.soldPlayers?.length && <p className="arena-empty">No players have been sold yet.</p>}
                      </div>
                    </div>
                  )}
                </section>

                <footer className="arena-footer">
                  <span>ILL AUCTION <i>·</i> INDEPENDENT CRICKET AUCTION SIMULATOR</span>
                  <span>LIVE DATA <i className="arena-live-dot" /> AUTO-REFRESHING</span>
                </footer>
              </section>
            )}
            {roomStep === 'launch' && (
              <>
                <div className="modal-icon"><Swords size={30} /></div>
                <span className="eyebrow">YOU'RE ALMOST READY</span>
                <h2>AUCTION SETUP COMPLETE</h2>
                <p className="modal-description">
                  Your {selectedTeam?.name} setup is ready for the next stage.
                </p>
                <div className="room-info">
                  <div><Trophy size={17} /><span>Franchise: {selectedTeam?.short}</span></div>
                  <div><Wallet size={17} /><span>Starting purse: ₹120 Crore</span></div>
                  <div><Bot size={17} /><span>AI franchises will manage the remaining teams</span></div>
                </div>
                <p className="modal-note">
                  You are registered in this room. The live auction screen and bidding engine are the next development stage.
                </p>
                <p className="modal-note">
                  Manager: {displayName} · Room: {generatedCode || roomCodeInput}
                </p>
                {roomError && <p className="modal-note">{roomError}</p>}
                <button className="modal-primary" onClick={startLiveAuction} disabled={liveBusy}>
                  <Gavel size={18} /> {liveBusy ? 'PREPARING AUCTION...' : 'START LIVE AUCTION'}
                </button>
              </>
            )}
          </div>
        </div>
      )}
    </div>
  )
}

export default App
