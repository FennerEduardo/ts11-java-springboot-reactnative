import { useState } from 'react';
import { Button, ScrollView, View } from 'react-native';
import { currentSession, type Session } from './src/api/auth';
import { SignInScreen } from './src/SignInScreen';
import { TransaccionReactivaConSpringWebFluxYReactNativeScreen } from './src/TransaccionReactivaConSpringWebFluxYReactNativeScreen';

const baseUrl = process.env.EXPO_PUBLIC_API_URL ?? 'http://10.0.2.2:8088';
const SCREENS = [{ id: 'transaccion-reactiva-con-spring-web-flux-y-react-native', label: "Transacción Reactiva con Spring WebFlux y React Native" }] as const;

export default function App() {
  const [session, setSession] = useState<Session | undefined>(currentSession());
  const [active, setActive] = useState<string>(SCREENS[0]?.id ?? '');

  return (
    <ScrollView>
      <SignInScreen baseUrl={baseUrl} onChange={setSession} />
      {session ? (
        <View>
          <View>
            {SCREENS.map(s => (
              <Button key={s.id} title={s.label} onPress={() => setActive(s.id)} />
            ))}
          </View>
          {active === 'transaccion-reactiva-con-spring-web-flux-y-react-native' ? <TransaccionReactivaConSpringWebFluxYReactNativeScreen baseUrl={baseUrl} /> : null}
        </View>
      ) : null}
    </ScrollView>
  );
}
