import React, { useState, useEffect, useCallback } from 'react';
import axios from 'axios';
import './Monitor.css';

const API_BASE = '/api/attraction';

function Monitor() {
    const [attractions, setAttractions] = useState([]);
    const [alerts, setAlerts] = useState([]);

    const fetchData = useCallback(async () => {
        try {
            const [monitorRes, alertsRes] = await Promise.all([
                axios.get(`${API_BASE}/monitor`),
                axios.get(`${API_BASE}/alerts`)
            ]);
            setAttractions(monitorRes.data);
            setAlerts(alertsRes.data);
        } catch (e) {
            console.error('获取监控数据失败', e);
        }
    }, []);

    useEffect(() => {
        fetchData();
        const timer = setInterval(fetchData, 3000);
        return () => clearInterval(timer);
    }, [fetchData]);

    const getStatusColor = (loadRate, congested) => {
        if (congested) return '#ff4d4f';
        if (loadRate >= 0.8) return '#faad14';
        if (loadRate >= 0.5) return '#fa8c16';
        return '#52c41a';
    };

    const getStatusLabel = (loadRate, congested, alertLevel) => {
        if (congested) {
            return alertLevel === 'CRITICAL' ? '严重拥堵' : '拥堵预警';
        }
        if (loadRate >= 0.8) return '较拥挤';
        if (loadRate >= 0.5) return '适中';
        return '通畅';
    };

    const getIcon = (code) => {
        const icons = {
            'cable-car': '🚡',
            'museum': '🏛️',
            'glass-bridge': '🌉',
            'waterfall': '🌊',
            'temple': '⛩️'
        };
        return icons[code] || '📍';
    };

    const totalPeople = attractions.reduce((sum, a) => sum + a.currentCount, 0);
    const congestedCount = attractions.filter(a => a.congested).length;

    return (
        <div className="monitor-app">
            <div className="monitor-bg"></div>

            <header className="monitor-header">
                <h1>📊 云顶景区 · 实时人流监控大屏</h1>
                <div className="header-stats">
                    <div className="stat-item">
                        <span className="stat-value">{attractions.length}</span>
                        <span className="stat-label">监控景点</span>
                    </div>
                    <div className="stat-item">
                        <span className="stat-value">{totalPeople}</span>
                        <span className="stat-label">在园总人数</span>
                    </div>
                    <div className="stat-item stat-alert">
                        <span className="stat-value">{congestedCount}</span>
                        <span className="stat-label">拥堵景点</span>
                    </div>
                </div>
            </header>

            {alerts.length > 0 && (
                <div className="alert-banner">
                    <div className="alert-scroll">
                        {alerts.map((alert, i) => (
                            <span key={i} className={`alert-item ${alert.level === 'CRITICAL' ? 'critical' : 'warning'}`}>
                                ⚠️ {alert.attractionName} 当前{alert.currentCount}人，超过承载量{alert.maxCapacity}人
                                {alert.level === 'CRITICAL' ? '【严重拥堵】' : '【拥堵预警】'}请立即疏导！
                            </span>
                        ))}
                    </div>
                </div>
            )}

            <div className="attractions-grid">
                {attractions.map(attr => {
                    const loadRate = attr.loadRate || 0;
                    const percent = Math.min(100, Math.round(loadRate * 100));
                    const color = getStatusColor(loadRate, attr.congested);
                    const label = getStatusLabel(loadRate, attr.congested, attr.alertLevel);
                    const isCongested = attr.congested;

                    return (
                        <div
                            key={attr.code}
                            className={`attraction-card ${isCongested ? 'congested' : ''}`}
                        >
                            {isCongested && <div className="pulse-ring"></div>}
                            <div className="card-header">
                                <span className="card-icon">{getIcon(attr.code)}</span>
                                <span className="card-name">{attr.name}</span>
                                <span
                                    className="status-badge"
                                    style={{ background: color }}
                                >
                                    {label}
                                </span>
                            </div>

                            <div className="card-body">
                                <div className="count-display">
                                    <span className="count-current" style={{ color }}>
                                        {attr.currentCount}
                                    </span>
                                    <span className="count-max">/ {attr.maxCapacity} 人</span>
                                </div>

                                <div className="load-bar">
                                    <div
                                        className="load-fill"
                                        style={{
                                            width: percent + '%',
                                            background: color
                                        }}
                                    />
                                </div>
                                <div className="load-percent" style={{ color }}>
                                    负载率 {percent}%
                                </div>
                            </div>

                            {isCongested && (
                                <div className="card-alert">
                                    🚨 {attr.alertLevel === 'CRITICAL'
                                        ? '严重拥堵！请立即疏导游客！'
                                        : '已超过承载量，请安排疏导'}
                                </div>
                            )}
                        </div>
                    );
                })}
            </div>

            {alerts.length > 0 && (
                <div className="alert-list">
                    <h2>📋 预警记录</h2>
                    <div className="alert-table">
                        <div className="alert-table-header">
                            <span>景点</span>
                            <span>当前人数</span>
                            <span>承载量</span>
                            <span>级别</span>
                            <span>预警时间</span>
                            <span>状态</span>
                        </div>
                        {alerts.map(alert => (
                            <div key={alert.id} className="alert-table-row">
                                <span>{alert.attractionName}</span>
                                <span className="alert-count">{alert.currentCount}</span>
                                <span>{alert.maxCapacity}</span>
                                <span className={`level-tag ${alert.level.toLowerCase()}`}>
                                    {alert.level === 'CRITICAL' ? '严重' : '预警'}
                                </span>
                                <span>{new Date(alert.alertTime).toLocaleTimeString()}</span>
                                <span className="status-active">进行中</span>
                            </div>
                        ))}
                    </div>
                </div>
            )}
        </div>
    );
}

export default Monitor;
