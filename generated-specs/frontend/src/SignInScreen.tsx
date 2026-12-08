import { useState } from 'react';
import { Button, Text, TextInput, View } from 'react-native';
import { currentSession, signIn, signOut, type Session } from './api/auth';

const DEFAULT_BASE_URL = process.env.EXPO_PUBLIC_API_URL ?? 'http://10.0.2.2:8088';

export function SignInScreen({ baseUrl = DEFAULT_BASE_URL, onChange }: { baseUrl?: string; onChange?: (session: Session | undefined) => void }) {
  const [session, setSession] = useState<Session | undefined>(currentSession());
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState<string | null>(null);

  async function submit() {
    setError(null);
    try {
      const next = await signIn(email, password, { baseUrl });
      setSession(next);
      onChange?.(next);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Sign-in failed');
    }
  }

  if (session) {
    return (
      <View accessibilityLabel="Signed in">
        <Text>{session.user.email}</Text>
        <Button title="Sign out" onPress={() => { signOut(); setSession(undefined); onChange?.(undefined); }} />
      </View>
    );
  }

  return (
    <View accessibilityLabel="Sign in">
      <TextInput testID="email" placeholder="Email" autoCapitalize="none" value={email} onChangeText={setEmail} />
      <TextInput testID="password" placeholder="Password" secureTextEntry value={password} onChangeText={setPassword} />
      <Button testID="sign-in" title="Sign in" onPress={submit} />
      {error ? <Text accessibilityRole="alert">{error}</Text> : null}
    </View>
  );
}
