package de.jakob.lotm.faction.shop;

public enum ShopCurrency {
   MONEY,
   QUESTS,
   POINTS,
   LOAN;

   public static final ShopCurrency[] COLUMNS = new ShopCurrency[]{MONEY, QUESTS, POINTS};

   public static ShopCurrency byId(int id) {
      ShopCurrency[] values = values();
      return id >= 0 && id < values.length ? values[id] : MONEY;
   }
}
