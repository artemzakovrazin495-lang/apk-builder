import React from 'react';
import { View, Text, FlatList, Image, StyleSheet, TouchableOpacity, SafeAreaView, ScrollView } from 'react-native';

const games = [
  { id: '1', title: 'EA SPORTS FC Mobile', subtitle: 'Спорт', img: 'https://upload.wikimedia.org/wikipedia/en/thumb/3/3a/EA_Sports_FC_Mobile_logo.png/220px-EA_Sports_FC_Mobile_logo.png' },
  { id: '2', title: '8 Ball Pool', subtitle: 'Спорт', img: 'https://play-lh.googleusercontent.com/3mG8nS7nW5kQ7b6Q7c7X5b9z6y8q8q8q8q8q8q8q8q8q8q8q8q8q8q8q8q8Q' },
  { id: '3', title: 'Township', subtitle: 'Головоломка', img: 'https://play-lh.googleusercontent.com/8k9l0m1n2o3p4q5r6s7t8u9v0w1x2y3z4a5b6c7d8e9f' },
];

const apps = [
  { id: '4', title: 'Microsoft Authenticator', subtitle: 'Бизнес', img: 'https://play-lh.googleusercontent.com/1a2b3c4d5e6f7g8h9i0j1k2l3m4n5o6p' },
  { id: '5', title: 'My Centra', subtitle: 'Покупки', img: 'https://play-lh.googleusercontent.com/9z8y7x6w5v4u3t2s1r0q9p8o7n6m5l4' },
];

const AppItem = ({ item }: any) => (
  <View style={styles.row}>
    <Image source={{ uri: item.img }} style={styles.icon} />
    <View style={styles.info}>
      <Text style={styles.title}>{item.title}</Text>
      <Text style={styles.subtitle}>{item.subtitle}</Text>
    </View>
    <TouchableOpacity style={styles.button}>
      <Text style={styles.buttonText}>ЗАГРУЗИТЬ</Text>
    </TouchableOpacity>
  </View>
);

export default function App() {
  return (
    <SafeAreaView style={styles.container}>
      <ScrollView>
        <Text style={styles.header}>Откройте Arcade {'>'}</Text>
        <FlatList data={games} renderItem={AppItem} keyExtractor={(i) => i.id} scrollEnabled={false} />
        <Text style={styles.header}>На базе ИИ {'>'}</Text>
        <FlatList data={apps} renderItem={AppItem} keyExtractor={(i) => i.id} scrollEnabled={false} />
      </ScrollView>
    </SafeAreaView>
  );
}

const styles = StyleSheet.create({
  container: { flex: 1, backgroundColor: '#000', padding: 16 },
  header: { color: '#fff', fontSize: 22, fontWeight: 'bold', marginVertical: 12 },
  row: { flexDirection: 'row', alignItems: 'center', marginVertical: 8, backgroundColor: '#1C1C1E', borderRadius: 12, padding: 10 },
  icon: { width: 64, height: 64, borderRadius: 16 },
  info: { flex: 1, marginLeft: 12 },
  title: { color: '#fff', fontSize: 16, fontWeight: '600' },
  subtitle: { color: '#8E8E93', fontSize: 13, marginTop: 2 },
  button: { backgroundColor: '#0A84FF', borderRadius: 20, paddingHorizontal: 16, paddingVertical: 6 },
  buttonText: { color: '#fff', fontWeight: 'bold', fontSize: 12 },
});
