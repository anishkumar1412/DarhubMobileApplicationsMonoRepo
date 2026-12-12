package com.darhub.krishikart.ui.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.darhub.krishikart.R
import com.darhub.krishikart.data.model.NotificationItem
import com.darhub.krishikart.data.model.NotificationType
import com.darhub.krishikart.databinding.ItemNotificationBinding
import com.darhub.krishikart.databinding.ItemNotificationHeaderBinding
import com.darhub.krishikart.ui.util.ProductImageMapper

class NotificationsAdapter(
    private val items: List<NotificationItem>,
    private val onItemClick: (NotificationItem) -> Unit
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    companion object {
        private const val TYPE_HEADER = 0
        private const val TYPE_ITEM = 1
    }

    override fun getItemViewType(position: Int): Int {
        return if (items[position].sectionHeader != null) TYPE_HEADER else TYPE_ITEM
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        return if (viewType == TYPE_HEADER) {
            HeaderViewHolder(ItemNotificationHeaderBinding.inflate(
                LayoutInflater.from(parent.context), parent, false))
        } else {
            NotificationViewHolder(ItemNotificationBinding.inflate(
                LayoutInflater.from(parent.context), parent, false))
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        val item = items[position]
        if (holder is HeaderViewHolder) {
            holder.binding.tvHeader.text = item.sectionHeader
        } else if (holder is NotificationViewHolder) {
            holder.bind(item)
            holder.itemView.setOnClickListener { onItemClick(item) }
        }
    }

    override fun getItemCount() = items.size

    class HeaderViewHolder(val binding: ItemNotificationHeaderBinding) : RecyclerView.ViewHolder(binding.root)

    class NotificationViewHolder(val binding: ItemNotificationBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(item: NotificationItem) {
            binding.tvNotifTitle.text = item.title
            binding.tvNotifMsg.text = item.message
            binding.tvNotifTime.text = item.time
            
            binding.vUnreadDot.visibility = if (item.isUnread) View.VISIBLE else View.GONE
            binding.llThumbnails.visibility = if (item.hasThumbnails) View.VISIBLE else View.GONE
            
            if (item.hasThumbnails) {
                val cartItems = item.cartItems ?: emptyList()
                if (cartItems.isNotEmpty()) {
                    binding.ivThumbnail1.visibility = View.VISIBLE
                    ProductImageMapper.loadProductImage(
                        binding.ivThumbnail1,
                        imageUrl = cartItems[0].imageUrl,
                        imageResId = cartItems[0].imageResId,
                        productName = cartItems[0].name
                    )

                    if (cartItems.size > 1) {
                        binding.ivThumbnail2.visibility = View.VISIBLE
                        ProductImageMapper.loadProductImage(
                            binding.ivThumbnail2,
                            imageUrl = cartItems[1].imageUrl,
                            imageResId = cartItems[1].imageResId,
                            productName = cartItems[1].name
                        )
                    } else {
                        binding.ivThumbnail2.visibility = View.GONE
                    }

                    if (cartItems.size > 2) {
                        binding.ivThumbnail3.visibility = View.VISIBLE
                        ProductImageMapper.loadProductImage(
                            binding.ivThumbnail3,
                            imageUrl = cartItems[2].imageUrl,
                            imageResId = cartItems[2].imageResId,
                            productName = cartItems[2].name
                        )
                    } else {
                        binding.ivThumbnail3.visibility = View.GONE
                    }
                } else if (item.type == NotificationType.PRODUCT_LAUNCH) {
                    binding.ivThumbnail1.visibility = View.VISIBLE
                    binding.ivThumbnail2.visibility = View.VISIBLE
                    binding.ivThumbnail3.visibility = View.VISIBLE
                    binding.ivThumbnail1.setImageResource(R.drawable.img_npk)
                    binding.ivThumbnail2.setImageResource(R.drawable.img_urea)
                    binding.ivThumbnail3.setImageResource(R.drawable.img_dap)
                } else {
                    binding.ivThumbnail1.visibility = View.VISIBLE
                    binding.ivThumbnail2.visibility = View.VISIBLE
                    binding.ivThumbnail3.visibility = View.VISIBLE
                    binding.ivThumbnail1.setImageResource(R.drawable.img_neem_oil)
                    binding.ivThumbnail2.setImageResource(R.drawable.img_npk)
                    binding.ivThumbnail3.setImageResource(R.drawable.img_paddy_seed)
                }
            }
            
            // Reset visibilities
            binding.tvNotifOrderId.visibility = View.GONE
            binding.tvStatusBadge.visibility = View.GONE
            binding.cvOfferBadge.visibility = View.GONE

            // Order ID
            if (item.orderId != null) {
                binding.tvNotifOrderId.visibility = View.VISIBLE
                binding.tvNotifOrderId.text = binding.root.context.getString(R.string.order_id_label_notif, item.orderId)
            }

            // Status Badge
            if (item.statusLabel != null) {
                binding.tvStatusBadge.visibility = View.VISIBLE
                binding.tvStatusBadge.text = item.statusLabel
            }

            // Offer Badge
            if (item.offerLabel1 != null) {
                binding.cvOfferBadge.visibility = View.VISIBLE
                binding.tvOfferLabel1.text = item.offerLabel1
                binding.tvOfferLabel2.text = item.offerLabel2 ?: ""
            }

            // Extra Items
            if (item.extraThumbnails > 0) {
                binding.tvExtraItems.visibility = View.VISIBLE
                binding.tvExtraItems.text = binding.root.context.getString(R.string.plus_more_items, item.extraThumbnails)
            } else {
                binding.tvExtraItems.visibility = View.GONE
            }

            val context = binding.root.context
            
            // Default colors for badge
            val defaultBadgeBg = ContextCompat.getColor(context, R.color.notif_out_for_delivery_bg)
            val defaultBadgeText = ContextCompat.getColor(context, R.color.notif_out_for_delivery_icon)
            binding.tvStatusBadge.backgroundTintList = android.content.res.ColorStateList.valueOf(defaultBadgeBg)
            binding.tvStatusBadge.setTextColor(defaultBadgeText)
            androidx.core.widget.TextViewCompat.setCompoundDrawableTintList(binding.tvStatusBadge, android.content.res.ColorStateList.valueOf(defaultBadgeText))

            when (item.type) {
                NotificationType.SHIPPED -> {
                    binding.cvIcon.setCardBackgroundColor(ContextCompat.getColor(context, R.color.notif_shipped_bg))
                    binding.ivIcon.setImageResource(R.drawable.ic_orders)
                    binding.ivIcon.setColorFilter(ContextCompat.getColor(context, R.color.notif_shipped_icon))
                    binding.tvStatusBadge.setCompoundDrawablesWithIntrinsicBounds(R.drawable.ic_truck_badge, 0, 0, 0)
                }
                NotificationType.DELIVERED -> {
                    binding.cvIcon.setCardBackgroundColor(android.graphics.Color.parseColor("#E3F2FD"))
                    binding.ivIcon.setImageResource(R.drawable.ic_cart)
                    binding.ivIcon.setColorFilter(android.graphics.Color.parseColor("#1976D2"))
                    binding.tvStatusBadge.setCompoundDrawablesWithIntrinsicBounds(R.drawable.ic_check_badge, 0, 0, 0)
                }
                NotificationType.OUT_FOR_DELIVERY -> {
                    binding.cvIcon.setCardBackgroundColor(ContextCompat.getColor(context, R.color.notif_confirmed_bg))
                    binding.ivIcon.setImageResource(R.drawable.ic_truck_badge)
                    binding.ivIcon.setColorFilter(ContextCompat.getColor(context, R.color.notif_confirmed_icon))
                    binding.tvStatusBadge.setCompoundDrawablesWithIntrinsicBounds(R.drawable.ic_truck_badge, 0, 0, 0)
                }
                NotificationType.CONFIRMED -> {
                    binding.cvIcon.setCardBackgroundColor(ContextCompat.getColor(context, R.color.notif_confirmed_bg))
                    binding.ivIcon.setImageResource(R.drawable.ic_orders)
                    binding.ivIcon.setColorFilter(ContextCompat.getColor(context, R.color.notif_confirmed_icon))
                    binding.tvStatusBadge.setCompoundDrawablesWithIntrinsicBounds(R.drawable.ic_check_badge, 0, 0, 0)
                }
                NotificationType.OFFER -> {
                    val color = ContextCompat.getColor(context, R.color.notif_offer_icon)
                    binding.cvIcon.setCardBackgroundColor(ContextCompat.getColor(context, R.color.notif_offer_bg))
                    binding.ivIcon.setImageResource(R.drawable.ic_discount_percent)
                    binding.ivIcon.setColorFilter(color)
                    binding.tvOfferLabel1.setTextColor(color)
                    binding.cvOfferBadge.setStrokeColor(android.content.res.ColorStateList.valueOf(color))
                }
                NotificationType.FREE_DELIVERY_OFFER -> {
                    val color = ContextCompat.getColor(context, R.color.offer_green_icon)
                    binding.cvIcon.setCardBackgroundColor(ContextCompat.getColor(context, R.color.offer_green_bg))
                    binding.ivIcon.setImageResource(R.drawable.ic_truck_badge)
                    binding.ivIcon.setColorFilter(color)
                    binding.tvOfferLabel1.setTextColor(color)
                    binding.cvOfferBadge.setStrokeColor(android.content.res.ColorStateList.valueOf(color))
                }
                NotificationType.WEEKEND_SALE -> {
                    val color = ContextCompat.getColor(context, R.color.offer_purple_icon)
                    binding.cvIcon.setCardBackgroundColor(ContextCompat.getColor(context, R.color.offer_purple_bg))
                    binding.ivIcon.setImageResource(R.drawable.ic_tag)
                    binding.ivIcon.setColorFilter(color)
                    binding.tvOfferLabel1.setTextColor(color)
                    binding.cvOfferBadge.setStrokeColor(android.content.res.ColorStateList.valueOf(color))
                }
                NotificationType.GARDEN_SALE -> {
                    val color = ContextCompat.getColor(context, R.color.offer_blue_icon)
                    binding.cvIcon.setCardBackgroundColor(ContextCompat.getColor(context, R.color.offer_blue_bg))
                    binding.ivIcon.setImageResource(R.drawable.ic_award)
                    binding.ivIcon.setColorFilter(color)
                    binding.tvOfferLabel1.setTextColor(color)
                    binding.cvOfferBadge.setStrokeColor(android.content.res.ColorStateList.valueOf(color))
                }
                NotificationType.MEMBER_OFFER -> {
                    val color = ContextCompat.getColor(context, R.color.offer_yellow_icon)
                    binding.cvIcon.setCardBackgroundColor(ContextCompat.getColor(context, R.color.offer_yellow_bg))
                    binding.ivIcon.setImageResource(R.drawable.ic_crown)
                    binding.ivIcon.setColorFilter(color)
                    binding.tvOfferLabel1.setTextColor(color)
                    binding.cvOfferBadge.setStrokeColor(android.content.res.ColorStateList.valueOf(color))
                }
                NotificationType.REFER_EARN -> {
                    val color = ContextCompat.getColor(context, R.color.offer_pink_icon)
                    binding.cvIcon.setCardBackgroundColor(ContextCompat.getColor(context, R.color.offer_pink_bg))
                    binding.ivIcon.setImageResource(R.drawable.ic_gift)
                    binding.ivIcon.setColorFilter(color)
                    binding.tvOfferLabel1.setTextColor(color)
                    binding.cvOfferBadge.setStrokeColor(android.content.res.ColorStateList.valueOf(color))
                }
                NotificationType.PRICE_DROP -> {
                    binding.cvIcon.setCardBackgroundColor(ContextCompat.getColor(context, R.color.notif_price_drop_bg))
                    binding.ivIcon.setImageResource(R.drawable.ic_notification_outline)
                    binding.ivIcon.setColorFilter(ContextCompat.getColor(context, R.color.notif_price_drop_icon))
                }
                NotificationType.WELCOME -> {
                    binding.cvIcon.setCardBackgroundColor(ContextCompat.getColor(context, R.color.notif_welcome_bg))
                    binding.ivIcon.setImageResource(R.drawable.ic_star)
                    binding.ivIcon.setColorFilter(ContextCompat.getColor(context, R.color.notif_welcome_icon))
                }
                NotificationType.PRODUCT_LAUNCH -> {
                    binding.cvIcon.setCardBackgroundColor(ContextCompat.getColor(context, R.color.notif_shipped_bg))
                    binding.ivIcon.setImageResource(R.drawable.ic_leaf)
                    binding.ivIcon.setColorFilter(ContextCompat.getColor(context, R.color.notif_shipped_icon))
                }
                NotificationType.DELIVERY_UPDATE -> {
                    binding.cvIcon.setCardBackgroundColor(ContextCompat.getColor(context, R.color.notif_delivered_bg))
                    binding.ivIcon.setImageResource(R.drawable.ic_truck_badge)
                    binding.ivIcon.setColorFilter(ContextCompat.getColor(context, R.color.notif_delivered_icon))
                }
                NotificationType.APP_UPDATE -> {
                    binding.cvIcon.setCardBackgroundColor(ContextCompat.getColor(context, R.color.offer_purple_bg))
                    binding.ivIcon.setImageResource(R.drawable.ic_mobile)
                    binding.ivIcon.setColorFilter(ContextCompat.getColor(context, R.color.offer_purple_icon))
                }
                NotificationType.FESTIVAL_SALE -> {
                    binding.cvIcon.setCardBackgroundColor(ContextCompat.getColor(context, R.color.notif_offer_bg))
                    binding.ivIcon.setImageResource(R.drawable.ic_tag)
                    binding.ivIcon.setColorFilter(ContextCompat.getColor(context, R.color.notif_offer_icon))
                }
                NotificationType.SUSTAINABILITY -> {
                    binding.cvIcon.setCardBackgroundColor(ContextCompat.getColor(context, R.color.notif_shipped_bg))
                    binding.ivIcon.setImageResource(R.drawable.ic_leaf)
                    binding.ivIcon.setColorFilter(ContextCompat.getColor(context, R.color.notif_shipped_icon))
                }
                NotificationType.SECURITY -> {
                    binding.cvIcon.setCardBackgroundColor(ContextCompat.getColor(context, R.color.notif_welcome_bg))
                    binding.ivIcon.setImageResource(R.drawable.ic_shield)
                    binding.ivIcon.setColorFilter(ContextCompat.getColor(context, R.color.notif_welcome_icon))
                }
                NotificationType.THANK_YOU -> {
                    binding.cvIcon.setCardBackgroundColor(ContextCompat.getColor(context, R.color.offer_pink_bg))
                    binding.ivIcon.setImageResource(R.drawable.ic_star)
                    binding.ivIcon.setColorFilter(ContextCompat.getColor(context, R.color.offer_pink_icon))
                }
            }
        }
    }
}
