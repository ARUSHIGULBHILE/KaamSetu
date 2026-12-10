import 'package:material_ui/material_ui.dart';
import 'package:kaamsetu/l10n/app_localizations.dart';

const kCategories = [
  'FARMING',
  'SOWING',
  'HARVESTING',
  'IRRIGATION',
  'WEEDING',
  'PLOWING',
  'PLANTING',
  'SPRAYING',
  'LIVESTOCK',
  'PACKING',
  'TRANSPORT',
  'OTHER',
];

String categoryLabel(AppLocalizations t, String code) {
  switch (code) {
    case 'FARMING':
      return t.cat_farming;
    case 'SOWING':
      return t.cat_sowing;
    case 'HARVESTING':
      return t.cat_harvesting;
    case 'IRRIGATION':
      return t.cat_irrigation;
    case 'WEEDING':
      return t.cat_weeding;
    case 'PLOWING':
      return t.cat_plowing;
    case 'PLANTING':
      return t.cat_planting;
    case 'SPRAYING':
      return t.cat_spraying;
    case 'LIVESTOCK':
      return t.cat_livestock;
    case 'PACKING':
      return t.cat_packing;
    case 'TRANSPORT':
      return t.cat_transport;
    default:
      return t.cat_other;
  }
}

IconData categoryIcon(String code) {
  switch (code) {
    case 'FARMING':
      return Icons.grass;
    case 'SOWING':
      return Icons.eco;
    case 'HARVESTING':
      return Icons.local_florist;
    case 'IRRIGATION':
      return Icons.water_drop;
    case 'WEEDING':
      return Icons.yard;
    case 'PLOWING':
      return Icons.agriculture;
    case 'PLANTING':
      return Icons.park;
    case 'SPRAYING':
      return Icons.air;
    case 'LIVESTOCK':
      return Icons.pets;
    case 'PACKING':
      return Icons.inventory_2;
    case 'TRANSPORT':
      return Icons.local_shipping;
    default:
      return Icons.handyman;
  }
}

Color categoryColor(String code) {
  switch (code) {
    case 'FARMING':
      return const Color(0xFF2E7D32);
    case 'SOWING':
      return const Color(0xFF558B2F);
    case 'HARVESTING':
      return const Color(0xFFEF6C00);
    case 'IRRIGATION':
      return const Color(0xFF0277BD);
    case 'WEEDING':
      return const Color(0xFF00897B);
    case 'PLOWING':
      return const Color(0xFFC62828);
    case 'PLANTING':
      return const Color(0xFF6A1B9A);
    case 'SPRAYING':
      return const Color(0xFF3949AB);
    case 'LIVESTOCK':
      return const Color(0xFF8D6E63);
    case 'PACKING':
      return const Color(0xFFF9A825);
    case 'TRANSPORT':
      return const Color(0xFF5D4037);
    default:
      return const Color(0xFF546E7A);
  }
}