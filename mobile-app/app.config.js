// 3 app rieng tu 1 ma nguon. Chon bang bien EXPO_PUBLIC_APP_VARIANT = customer | driver | admin (mac dinh customer).
//   customer: Xe Ghep Mien Bac  (iOS, Android, Web)   driver: Xe Ghep Tai Xe (iOS, Android)   admin: Xe Ghep Quan Tri (Web)
const VARIANT = ['driver', 'admin'].includes(process.env.EXPO_PUBLIC_APP_VARIANT) ? process.env.EXPO_PUBLIC_APP_VARIANT : 'customer';

const APPS = {
  customer: { name: 'Xe Ghép Miền Bắc', slug: 'xe-ghep-khach-hang', id: 'vn.datvexe.khachhang', scheme: 'xeghep', color: '#E8F0FE' },
  driver: { name: 'Xe Ghép Tài Xế', slug: 'xe-ghep-tai-xe', id: 'vn.datvexe.taixe', scheme: 'xegheptaixe', color: '#E6F4F1' },
  admin: { name: 'Xe Ghép Quản Trị', slug: 'xe-ghep-quan-tri', id: 'vn.datvexe.quantri', scheme: 'xeghepquantri', color: '#E2E8F0' },
};

module.exports = ({ config }) => {
  const a = APPS[VARIANT];
  // Chi app tai xe xin quyen vi tri (gui vi tri xe cho khach theo doi).
  const plugins = (config.plugins || []).filter((p) => (Array.isArray(p) ? p[0] : p) !== 'expo-location');
  if (VARIANT === 'driver') {
    plugins.push(['expo-location', {
      locationWhenInUsePermission: 'Xe Ghép Tài Xế dùng vị trí để gửi vị trí xe cho khách theo dõi khi bạn đang chạy chuyến.',
    }]);
  }
  plugins.push(['expo-image-picker', {
    photosPermission: 'Cho phép chọn ảnh giấy phép lái xe từ thư viện.',
    cameraPermission: 'Cho phép chụp ảnh giấy phép lái xe.',
  }]);
  return {
    ...config,
    name: a.name,
    slug: a.slug,
    scheme: a.scheme,
    // Quan tri chi co ban web; tai xe khong co ban web.
    platforms: VARIANT === 'admin' ? ['web'] : VARIANT === 'driver' ? ['ios', 'android'] : ['ios', 'android', 'web'],
    ios: { ...config.ios, bundleIdentifier: a.id },
    android: { ...config.android, package: a.id, adaptiveIcon: { ...config.android.adaptiveIcon, backgroundColor: a.color } },
    web: { ...config.web, name: a.name, shortName: a.name },
    plugins,
    extra: { ...config.extra, variant: VARIANT },
  };
};
