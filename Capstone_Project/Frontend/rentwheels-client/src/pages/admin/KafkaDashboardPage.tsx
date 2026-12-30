import React, { useState } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import {
  BarChart, Bar, XAxis, YAxis, Tooltip, ResponsiveContainer, CartesianGrid,
} from 'recharts';
import {
  Activity, ArrowRight, CheckCircle2, Database, Layers, Radio, RefreshCw, Send, ServerCrash, Users,
} from 'lucide-react';
import { kafkaApi, type KafkaEventDto, type KafkaPublishAckDto } from '@/services/endpoints';
import { PageHeader, StatCard, StatusBadge, useToast } from '@/components/common/ui';
import { extractErrorMessage, formatDateTime } from '@/utils/format';

const EVENT_PRESETS: Record<string, { eventType: string; title: string; message: string }> = {
  'booking-events': {
    eventType: 'BOOKING_CONFIRMED',
    title: 'Booking RW-DEMO01 Confirmed',
    message: 'Live demo booking confirmation published via Apache Kafka.',
  },
  'payment-events': {
    eventType: 'PAYMENT_SUCCEEDED',
    title: 'Payment Verified (Demo)',
    message: 'HMAC-SHA256 payment event streamed through payment-events topic.',
  },
  'user-events': {
    eventType: 'DOCUMENT_VERIFIED',
    title: 'Driving Licence Verified',
    message: 'Verification notification emitted from user-events topic.',
  },
  'maintenance-events': {
    eventType: 'MAINTENANCE_CREATED',
    title: 'Vehicle Inspection Alert',
    message: 'Routine inspection alert dispatched on maintenance-events topic.',
  },
};

export function KafkaDashboardPage() {
  const qc = useQueryClient();
  const { toast } = useToast();
  const [autoRefresh, setAutoRefresh] = useState(true);
  const [eventFilter, setEventFilter] = useState('');
  const [selectedEvent, setSelectedEvent] = useState<KafkaEventDto | null>(null);
  const [lastAck, setLastAck] = useState<KafkaPublishAckDto | null>(null);

  const [topic, setTopic] = useState('booking-events');
  const [eventType, setEventType] = useState(EVENT_PRESETS['booking-events'].eventType);
  const [title, setTitle] = useState(EVENT_PRESETS['booking-events'].title);
  const [message, setMessage] = useState(EVENT_PRESETS['booking-events'].message);

  const { data: overview, isFetching: loadingOverview, refetch: refetchOverview } = useQuery({
    queryKey: ['kafka-overview'],
    queryFn: kafkaApi.overview,
    refetchInterval: autoRefresh ? 5000 : false,
    retry: false,
  });

  const { data: events = [], refetch: refetchEvents } = useQuery({
    queryKey: ['kafka-events', eventFilter],
    queryFn: () => kafkaApi.events(eventFilter || undefined),
    refetchInterval: autoRefresh ? 3000 : false,
    retry: false,
  });

  const publishMut = useMutation({
    mutationFn: () => kafkaApi.publishTestEvent({ topic, eventType, title, message }),
    onSuccess: (ack) => {
      setLastAck(ack);
      toast(`Published to ${ack.topic} [partition ${ack.partition}, offset ${ack.offset}]`);
      setTimeout(() => {
        qc.invalidateQueries({ queryKey: ['kafka-overview'] });
        qc.invalidateQueries({ queryKey: ['kafka-events'] });
      }, 600);
    },
    onError: (err) => toast(extractErrorMessage(err), 'error'),
  });

  const handleTopicChange = (nextTopic: string) => {
    setTopic(nextTopic);
    const preset = EVENT_PRESETS[nextTopic];
    if (preset) {
      setEventType(preset.eventType);
      setTitle(preset.title);
      setMessage(preset.message);
    }
  };

  const chartData = Object.entries(overview?.eventsByTopic || {}).map(([name, count]) => ({
    topic: name.replace('-events', ''),
    events: Number(count || 0),
  }));

  const uniqueEventTypes = Array.from(new Set(events.map((e) => e.eventType)));
  const connected = Boolean(overview?.brokerConnected);

  return (
    <div className="space-y-6">
      <PageHeader
        title="Apache Kafka Event Dashboard"
        subtitle="Live broker health, partitioned topics, consumer groups, event producer, and consumed event stream."
        action={
          <>
            <button
              onClick={() => setAutoRefresh((v) => !v)}
              className={`inline-flex items-center gap-1.5 rounded-lg border px-3 py-2 text-xs font-semibold transition ${
                autoRefresh
                  ? 'border-emerald-300 bg-emerald-50 text-emerald-800'
                  : 'border-steel-300 bg-white text-steel-600'
              }`}
            >
              <Radio className={`h-3.5 w-3.5 ${autoRefresh ? 'animate-pulse' : ''}`} />
              Auto-Refresh: {autoRefresh ? 'ON' : 'OFF'}
            </button>
            <button
              onClick={() => { refetchOverview(); refetchEvents(); }}
              className="rw-btn-secondary py-2 text-xs"
            >
              <RefreshCw className={`h-3.5 w-3.5 ${loadingOverview ? 'animate-spin' : ''}`} /> Refresh
            </button>
          </>
        }
      />

      {/* Broker Connection Banner */}
      <div
        className={`rw-card flex flex-col gap-3 p-4 sm:flex-row sm:items-center sm:justify-between ${
          connected
            ? 'border-emerald-200 bg-emerald-50/70'
            : 'border-amber-200 bg-amber-50/70'
        }`}
      >
        <div className="flex items-start gap-3">
          {connected ? (
            <CheckCircle2 className="mt-0.5 h-5 w-5 shrink-0 text-emerald-600" />
          ) : (
            <ServerCrash className="mt-0.5 h-5 w-5 shrink-0 text-amber-600" />
          )}
          <div>
            <p className={`text-sm font-bold ${connected ? 'text-emerald-900' : 'text-amber-900'}`}>
              {connected
                ? `Kafka Broker Connected (${overview?.brokerCount} node${overview?.brokerCount === 1 ? '' : 's'})`
                : 'Kafka Broker Offline — Showing Configured Topology & Persisted Events'}
            </p>
            <p className="mt-0.5 text-xs text-steel-700">
              Bootstrap: <code className="rounded bg-white/80 px-1.5 py-0.5 font-mono">{overview?.bootstrapServers || 'localhost:9092'}</code>
              {overview?.clusterId && (
                <> · Cluster ID: <code className="rounded bg-white/80 px-1.5 py-0.5 font-mono">{overview.clusterId}</code></>
              )}
              {!connected && (
                <> · Start broker with <code className="rounded bg-white/80 px-1.5 py-0.5 font-mono">docker compose up kafka kafka-ui -d</code> (or local Kafka KRaft on port 9092).</>
              )}
            </p>
          </div>
        </div>
        <StatusBadge status={connected ? 'AVAILABLE' : 'PENDING'} className="shrink-0" />
      </div>

      {/* KPI Cards */}
      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
        <StatCard
          label="Broker Status"
          value={connected ? 'ONLINE' : 'OFFLINE'}
          subtext={overview?.bootstrapServers || 'localhost:9092'}
          icon={Activity}
          accent={connected ? 'green' : 'amber'}
        />
        <StatCard
          label="Kafka Topics"
          value={overview?.topics?.length ?? 4}
          subtext="3 partitions each · JSON"
          icon={Layers}
        />
        <StatCard
          label="Consumer Groups"
          value={overview?.consumerGroups?.length ?? 3}
          subtext="Independent fan-out"
          icon={Users}
          accent="navy"
        />
        <StatCard
          label="Events Consumed"
          value={overview?.totalEventsConsumed ?? 0}
          subtext="Persisted in notification_db"
          icon={Database}
          accent="green"
        />
      </div>

      {/* Visual Kafka Pipeline Topology */}
      <div className="rw-card p-6">
        <h2 className="text-base font-bold text-navy-900 mb-4">Event Streaming Topology</h2>
        <div className="grid gap-4 lg:grid-cols-3 items-center">
          <div className="space-y-2">
            <p className="text-[11px] font-bold uppercase tracking-wider text-steel-500">Producers (Microservices)</p>
            {['booking-service', 'payment-service', 'user-service', 'maintenance-service'].map((svc) => (
              <div key={svc} className="flex items-center justify-between rounded-lg border border-steel-200 bg-steel-50 px-3 py-2 text-xs font-semibold text-navy-900">
                <span>{svc}</span>
                <ArrowRight className="h-3.5 w-3.5 text-steel-400" />
              </div>
            ))}
          </div>

          <div className="rounded-xl border-2 border-navy-900 bg-navy-900 p-4 text-white space-y-2">
            <p className="text-[11px] font-bold uppercase tracking-wider text-blue-200 text-center">
              Apache Kafka Broker (KRaft)
            </p>
            {(overview?.topics || []).map((t) => (
              <div key={t.name} className="flex items-center justify-between rounded-lg bg-white/10 px-3 py-2 text-xs">
                <span className="font-mono font-semibold">{t.name}</span>
                <span className="rounded bg-white/15 px-1.5 py-0.5 text-[10px]">{t.partitions}P</span>
              </div>
            ))}
          </div>

          <div className="space-y-2">
            <p className="text-[11px] font-bold uppercase tracking-wider text-steel-500">Consumer Groups</p>
            {(overview?.consumerGroups || []).map((g) => (
              <div key={g.groupId} className="rounded-lg border border-steel-200 bg-steel-50 px-3 py-2.5">
                <div className="flex items-center justify-between text-xs font-semibold text-navy-900">
                  <span className="font-mono">{g.groupId}</span>
                  <span className="text-[10px] text-steel-500">{g.members} member(s)</span>
                </div>
                <p className="mt-1 text-[10px] text-steel-500">{g.subscribedTopics.join(', ')}</p>
              </div>
            ))}
          </div>
        </div>
      </div>

      {/* Chart + Live Test Event Producer */}
      <div className="grid gap-6 lg:grid-cols-2">
        <div className="rw-card p-5">
          <h2 className="text-base font-bold text-navy-900 mb-4">Consumed Events by Topic</h2>
          <div className="h-64">
            <ResponsiveContainer width="100%" height="100%">
              <BarChart data={chartData}>
                <CartesianGrid strokeDasharray="3 3" stroke="#e2e8f0" />
                <XAxis dataKey="topic" tick={{ fontSize: 12 }} />
                <YAxis allowDecimals={false} tick={{ fontSize: 12 }} />
                <Tooltip />
                <Bar dataKey="events" fill="#0f1f3d" radius={[6, 6, 0, 0]} />
              </BarChart>
            </ResponsiveContainer>
          </div>
        </div>

        <div className="rw-card p-5 space-y-3">
          <h2 className="text-base font-bold text-navy-900 flex items-center gap-2">
            <Send className="h-4 w-4 text-navy-700" /> Publish Live Demo Event
          </h2>
          <p className="text-xs text-steel-500">
            Sends a real JSON message through <code className="font-mono">KafkaTemplate</code> to demonstrate producer → topic → consumer flow live.
          </p>
          <div className="grid gap-3 sm:grid-cols-2">
            <div>
              <label className="rw-label">Topic</label>
              <select value={topic} onChange={(e) => handleTopicChange(e.target.value)} className="rw-input">
                {Object.keys(EVENT_PRESETS).map((t) => (
                  <option key={t} value={t}>{t}</option>
                ))}
              </select>
            </div>
            <div>
              <label className="rw-label">Event Type</label>
              <input value={eventType} onChange={(e) => setEventType(e.target.value)} className="rw-input font-mono text-xs" />
            </div>
          </div>
          <div>
            <label className="rw-label">Title</label>
            <input value={title} onChange={(e) => setTitle(e.target.value)} className="rw-input" />
          </div>
          <div>
            <label className="rw-label">Message</label>
            <input value={message} onChange={(e) => setMessage(e.target.value)} className="rw-input" />
          </div>
          <button
            onClick={() => publishMut.mutate()}
            disabled={publishMut.isPending}
            className="rw-btn-primary w-full"
          >
            <Send className="h-4 w-4" />
            {publishMut.isPending ? 'Publishing to Kafka...' : `Publish to ${topic}`}
          </button>

          {lastAck && (
            <div className="rounded-lg border border-emerald-200 bg-emerald-50 p-3 text-xs text-emerald-900 font-mono">
              ACK → topic=<strong>{lastAck.topic}</strong> · partition=<strong>{lastAck.partition}</strong> · offset=<strong>{lastAck.offset}</strong> · key={lastAck.key}
            </div>
          )}
        </div>
      </div>

      {/* Topics Table */}
      <div className="rw-card overflow-x-auto">
        <div className="border-b border-steel-200 px-5 py-4">
          <h2 className="text-base font-bold text-navy-900">Kafka Topics Metadata</h2>
        </div>
        <table className="w-full text-left text-sm">
          <thead className="border-b border-steel-200 bg-steel-50 text-xs font-bold uppercase text-steel-500">
            <tr>
              <th className="p-4">Topic</th>
              <th className="p-4">Producer</th>
              <th className="p-4">Key</th>
              <th className="p-4">Partitions</th>
              <th className="p-4">Consumer Groups</th>
              <th className="p-4">Events</th>
              <th className="p-4">Status</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-steel-100">
            {(overview?.topics || []).map((t) => (
              <tr key={t.name}>
                <td className="p-4 font-mono font-bold text-navy-900">{t.name}</td>
                <td className="p-4 text-xs">{t.producer}</td>
                <td className="p-4 font-mono text-xs">{t.partitionKey}</td>
                <td className="p-4 font-semibold">{t.partitions}</td>
                <td className="p-4 text-xs text-steel-600">{t.consumerGroups.join(', ')}</td>
                <td className="p-4 font-bold">{t.eventCount}</td>
                <td className="p-4"><StatusBadge status={t.status === 'ACTIVE' ? 'ACTIVE' : t.status === 'OFFLINE' ? 'INACTIVE' : 'PENDING'} /></td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>

      {/* Live Consumed Events Feed */}
      <div className="rw-card overflow-hidden">
        <div className="flex flex-col gap-3 border-b border-steel-200 px-5 py-4 sm:flex-row sm:items-center sm:justify-between">
          <div>
            <h2 className="text-base font-bold text-navy-900">Recent Consumed Events Stream</h2>
            <p className="text-xs text-steel-500">Click any row to inspect its event payload.</p>
          </div>
          <select
            value={eventFilter}
            onChange={(e) => setEventFilter(e.target.value)}
            className="rw-input w-56 py-2 text-xs"
          >
            <option value="">All Event Types</option>
            {uniqueEventTypes.map((et) => (
              <option key={et} value={et}>{et}</option>
            ))}
          </select>
        </div>
        <div className="overflow-x-auto">
          <table className="w-full text-left text-sm">
            <thead className="border-b border-steel-200 bg-steel-50 text-xs font-bold uppercase text-steel-500">
              <tr>
                <th className="p-4">Topic</th>
                <th className="p-4">Event Type</th>
                <th className="p-4">Title</th>
                <th className="p-4">Recipient</th>
                <th className="p-4">Timestamp</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-steel-100">
              {events.length === 0 ? (
                <tr>
                  <td colSpan={5} className="p-10 text-center text-sm text-steel-500">
                    No Kafka events consumed yet. Start the Kafka broker and publish a demo event above (or complete a booking/payment).
                  </td>
                </tr>
              ) : (
                events.map((ev) => (
                  <tr
                    key={ev.id}
                    onClick={() => setSelectedEvent(selectedEvent?.id === ev.id ? null : ev)}
                    className="cursor-pointer transition hover:bg-navy-50/40"
                  >
                    <td className="p-4 font-mono text-xs font-semibold text-navy-900">{ev.topic}</td>
                    <td className="p-4">
                      <span
                        className={`inline-flex items-center rounded-full border px-2.5 py-0.5 font-mono text-[10px] font-semibold ${
                          ev.eventType.includes('FAIL') || ev.eventType.includes('CANCEL') || ev.eventType.includes('REJECT')
                            ? 'border-red-200 bg-red-50 text-red-700'
                            : 'border-emerald-200 bg-emerald-50 text-emerald-700'
                        }`}
                      >
                        {ev.eventType}
                      </span>
                    </td>
                    <td className="p-4">
                      <p className="font-semibold text-navy-900">{ev.title}</p>
                      <p className="text-xs text-steel-500 truncate max-w-md">{ev.message}</p>
                    </td>
                    <td className="p-4 text-xs text-steel-600">{ev.recipientEmail || `User #${ev.userId ?? '—'}`}</td>
                    <td className="p-4 text-xs text-steel-500 whitespace-nowrap">{formatDateTime(ev.createdAt)}</td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
        {selectedEvent && (
          <div className="border-t border-steel-200 bg-navy-950 p-4 text-xs text-emerald-300 font-mono overflow-x-auto">
            <p className="mb-2 text-[10px] font-bold uppercase tracking-wider text-steel-400">Event Payload JSON</p>
            <pre>{JSON.stringify(selectedEvent, null, 2)}</pre>
          </div>
        )}
      </div>
    </div>
  );
}
