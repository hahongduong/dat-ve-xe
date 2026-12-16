import React from 'react';
import { Modal, Platform, Pressable, Text, View } from 'react-native';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import { C, R } from './theme';
import { Icon } from './ui';

/** Hop thoai truot tu duoi len (tren web hien giua man hinh, rong toi da 520). */
export function Sheet({ visible, title, onClose, children, footer }: {
  visible: boolean; title: string; onClose: () => void; children: React.ReactNode; footer?: React.ReactNode;
}) {
  const insets = useSafeAreaInsets();
  return (
    <Modal visible={visible} transparent animationType={Platform.OS === 'web' ? 'none' : 'slide'} onRequestClose={onClose}>
      <Pressable onPress={onClose} style={{ flex: 1, backgroundColor: 'rgba(16,24,40,.45)', justifyContent: 'flex-end', alignItems: 'center' }}>
        <Pressable onPress={() => {}} style={{ width: '100%', maxWidth: 560, maxHeight: '86%', backgroundColor: C.card,
          borderTopLeftRadius: R.xl, borderTopRightRadius: R.xl, paddingBottom: Math.max(insets.bottom, 12) }}>
          <View style={{ flexDirection: 'row', alignItems: 'center', padding: 16, borderBottomWidth: 1, borderColor: C.line }}>
            <Text style={{ flex: 1, fontSize: 17, fontWeight: '800', color: C.text }}>{title}</Text>
            <Pressable onPress={onClose} hitSlop={10}><Icon name="close" size={24} color={C.sub} /></Pressable>
          </View>
          {children}
          {footer && <View style={{ paddingHorizontal: 16, paddingTop: 10 }}>{footer}</View>}
        </Pressable>
      </Pressable>
    </Modal>
  );
}
