import { useEffect, useMemo, useState } from 'react';
import { Button, Text, TextInput, View } from 'react-native';
import { COMMANDS, COMMAND_FIELDS, CommandName, CommandResult, createTransaccionReactivaConSpringWebFluxYReactNativeClient, TransaccionReactivaConSpringWebFluxYReactNativeClient, TransaccionReactivaConSpringWebFluxYReactNativeItem } from './api/transaccion-reactiva-con-spring-web-flux-y-react-native-client';

const DEFAULT_BASE_URL = process.env.EXPO_PUBLIC_API_URL ?? 'http://10.0.2.2:8088';
const newKey = () => globalThis.crypto?.randomUUID?.() ?? Math.random().toString(36).slice(2);

export function TransaccionReactivaConSpringWebFluxYReactNativeScreen({ client, baseUrl = DEFAULT_BASE_URL }: { client?: TransaccionReactivaConSpringWebFluxYReactNativeClient; baseUrl?: string }) {
  const api = useMemo(() => client ?? createTransaccionReactivaConSpringWebFluxYReactNativeClient({ baseUrl }), [client, baseUrl]);
  const [aggregateId, setAggregateId] = useState('');
  const [values, setValues] = useState<Record<string, string>>({});
  const [items, setItems] = useState<TransaccionReactivaConSpringWebFluxYReactNativeItem[]>([]);
  const [events, setEvents] = useState<CommandResult[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);

  useEffect(() => {
    if (typeof api.list !== 'function') return;
    void api.list().then(page => setItems(page.items ?? [])).catch(() => { /* wait for auth */ });
  }, [api]);

  async function run(command: CommandName) {
    setLoading(true);
    setError(null);
    try {
      const fields = COMMAND_FIELDS[command] ?? [];
      const payload = fields.length
        ? Object.fromEntries(fields.filter(f => values[f.name] !== undefined && values[f.name] !== '').map(f => [f.name, values[f.name]]))
        : undefined;
      const event = await api.execute(aggregateId, command, payload && Object.keys(payload).length ? payload : undefined, { idempotencyKey: newKey() });
      setEvents(prev => [...prev, event]);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Request failed');
    } finally {
      setLoading(false);
    }
  }

  const allFields = Array.from(new Set(COMMANDS.flatMap(c => (COMMAND_FIELDS[c] ?? []).map(f => f.name))));

  return (
    <View accessibilityLabel="Transacción Reactiva con Spring WebFlux y React Native">
      <Text accessibilityRole="header">Transacción Reactiva con Spring WebFlux y React Native</Text>
      <TextInput testID="aggregate-id" placeholder="Aggregate id" value={aggregateId} onChangeText={setAggregateId} />
      {allFields.map(field => (
        <TextInput
          key={field}
          testID={`field-${field}`}
          placeholder={field}
          value={values[field] ?? ''}
          onChangeText={v => setValues(prev => ({ ...prev, [field]: v }))}
        />
      ))}
      {COMMANDS.map(command => (
        <Button key={command} testID={command} title={command} disabled={!aggregateId || loading} onPress={() => run(command)} />
      ))}
      {error ? <Text accessibilityRole="alert">{error}</Text> : null}
      {items.map(item => (
        <Text key={item.id} testID={`item-${item.id}`}>
          {item.id} ({item.state} v{item.version})
        </Text>
      ))}
      {events.map(e => (
        <Text key={`${e.aggregateId}-${e.version}`}>
          {e.type} v{e.version}
        </Text>
      ))}
    </View>
  );
}
