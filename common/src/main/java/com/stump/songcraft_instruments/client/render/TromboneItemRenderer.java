package com.stump.songcraft_instruments.client.render;

import com.stump.songcraft_instruments.client.model.TromboneItemModel;
import com.stump.songcraft_instruments.item.TromboneItem;
import software.bernie.geckolib.renderer.GeoItemRenderer;

public class TromboneItemRenderer extends GeoItemRenderer<TromboneItem> {

    public TromboneItemRenderer() {
        super(new TromboneItemModel());
    }
}
