import React, { useState, useEffect, useCallback } from 'react';
import axios from 'axios';
import Monitor from './Monitor';
import './App.css';

const API_BASE = '/api/seckill';

function App() {
    const [page, setPage] = useState('seckill');
    const [idCard, setIdCard] = useState('');
    const [holderName, setHolderName] = useState('');
    const [remaining, setRemaining] = useState(1000);
    const [message, setMessage] = useState('');
    const [messageType, setMessageType] = useState('');
    const [loading, setLoading] = useState(false);
    const [countdown, setCountdown] = useState('');
    const [saleStarted, setSaleStarted] = useState(false);

    const fetchStock = useCallback(async () => {
        try {
            const res = await axios.get(`${API_BASE}/stock`);
            setRemaining(res.data.remaining);
        } catch (e) {
            console.error('获取库存失败', e);
        }
    }, []);

    const updateCountdown = useCallback(() => {
        const now = new Date();
        const target = new Date(now);
        target.setHours(10, 0, 0, 0);
        if (now >= target) {
            setSaleStarted(true);
            setCountdown('秒杀进行中！');
            return;
        }
        setSaleStarted(false);
        const diff = target - now;
        const h = Math.floor(diff / 3600000);
        const m = Math.floor((diff % 3600000) / 60000);
        const s = Math.floor((diff % 60000) / 1000);
        setCountdown(`${h}时${m}分${s}秒`);
    }, []);

    useEffect(() => {
        fetchStock();
        const stockTimer = setInterval(fetchStock, 3000);
        return () => clearInterval(stockTimer);
    }, [fetchStock]);

    useEffect(() => {
        updateCountdown();
        const cdTimer = setInterval(updateCountdown, 1000);
        return () => clearInterval(cdTimer);
    }, [updateCountdown]);

    const handleBuy = async () => {
        if (!idCard || idCard.length !== 18) {
            setMessage('请输入正确的18位身份证号');
            setMessageType('error');
            return;
        }
        if (!holderName.trim()) {
            setMessage('请输入姓名');
            setMessageType('error');
            return;
        }

        setLoading(true);
        setMessage('');
        try {
            const res = await axios.post(`${API_BASE}/buy`, {
                idCard: idCard,
                holderName: holderName.trim()
            });
            if (res.data.success) {
                setMessage(res.data.message);
                setMessageType('success');
            } else {
                setMessage(res.data.message);
                setMessageType('error');
            }
            fetchStock();
        } catch (e) {
            setMessage('网络异常，请重试');
            setMessageType('error');
        }
        setLoading(false);
    };

    if (page === 'monitor') {
        return (
            <div>
                <nav className="nav-bar">
                    <button className="nav-btn" onClick={() => setPage('seckill')}>🎫 门票秒杀</button>
                    <button className="nav-btn active">📊 监控大屏</button>
                </nav>
                <Monitor />
            </div>
        );
    }

    const stockPercent = Math.max(0, (remaining / 1000) * 100);
    const stockColor = remaining > 500 ? '#52c41a' : remaining > 100 ? '#faad14' : '#ff4d4f';

    return (
        <div>
            <nav className="nav-bar">
                <button className="nav-btn active">🎫 门票秒杀</button>
                <button className="nav-btn" onClick={() => setPage('monitor')}>📊 监控大屏</button>
            </nav>
            <div className="app">
                <div className="bg-decor"></div>
                <header className="header">
                    <div className="header-icon">🏔️</div>
                    <h1>云顶景区 · 特惠门票秒杀</h1>
                    <p className="subtitle">每日限量 1000 张 · 10:00 准时开抢</p>
                </header>
                <div className="main-card">
                    <div className="countdown-section">
                        <div className="countdown-label">
                            {saleStarted ? '🔥 秒杀进行中' : '⏰ 距离开抢'}
                        </div>
                        <div className={`countdown-time ${saleStarted ? 'active' : ''}`}>
                            {countdown}
                        </div>
                    </div>
                    <div className="stock-section">
                        <div className="stock-header">
                            <span>剩余库存</span>
                            <span className="stock-number" style={{ color: stockColor }}>
                                {remaining} / 1000
                            </span>
                        </div>
                        <div className="stock-bar">
                            <div className="stock-fill" style={{ width: stockPercent + '%', background: stockColor }} />
                        </div>
                    </div>
                    <div className="form-section">
                        <div className="form-group">
                            <label>姓名</label>
                            <input type="text" placeholder="请输入真实姓名" value={holderName} onChange={e => setHolderName(e.target.value)} disabled={loading} />
                        </div>
                        <div className="form-group">
                            <label>身份证号</label>
                            <input type="text" placeholder="请输入18位身份证号" maxLength={18} value={idCard} onChange={e => setIdCard(e.target.value)} disabled={loading} />
                        </div>
                    </div>
                    <button className={`buy-btn ${loading ? 'loading' : ''} ${remaining <= 0 ? 'sold-out' : ''}`} onClick={handleBuy} disabled={loading || remaining <= 0}>
                        {loading ? '抢票中...' : remaining <= 0 ? '已售罄' : '立即抢票'}
                    </button>
                    {message && (
                        <div className={`message ${messageType}`}>
                            {messageType === 'success' ? '✅ ' : '❌ '}{message}
                        </div>
                    )}
                </div>
                <footer className="footer">
                    <p>景区入口请刷身份证验票通行 · 门票当日有效</p>
                </footer>
            </div>
        </div>
    );
}

export default App;
