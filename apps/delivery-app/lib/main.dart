import 'package:flutter/material.dart';
import 'screens/deliveries_screen.dart';

void main() => runApp(const SaharaDeliveryApp());

class SaharaDeliveryApp extends StatelessWidget {
  const SaharaDeliveryApp({super.key});

  @override
  Widget build(BuildContext context) {
    return MaterialApp(
      title: 'Sahara Delivery',
      debugShowCheckedModeBanner: false,
      theme: ThemeData(
        colorSchemeSeed: const Color(0xFF0B5E3B),
        useMaterial3: true,
        scaffoldBackgroundColor: const Color(0xFFF5F6F3),
        appBarTheme: const AppBarTheme(
          backgroundColor: Color(0xFF0B5E3B),
          foregroundColor: Colors.white,
          elevation: 0,
        ),
        filledButtonTheme: FilledButtonThemeData(
          style: FilledButton.styleFrom(
            backgroundColor: const Color(0xFF0B5E3B),
            shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(10)),
          ),
        ),
      ),
      home: const DeliveriesScreen(),
    );
  }
}
