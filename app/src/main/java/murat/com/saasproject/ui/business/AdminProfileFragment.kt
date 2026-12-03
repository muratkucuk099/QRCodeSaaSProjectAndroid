package murat.com.saasproject.ui.business

import android.os.Bundle
import android.view.View
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import murat.com.saasproject.R
import murat.com.saasproject.data.model.BusinessProfileStats
import murat.com.saasproject.databinding.FragmentAdminProfileBinding
import murat.com.saasproject.databinding.ItemStatRowBinding
import murat.com.saasproject.ui.account.AccountMenuBottomSheet
import murat.com.saasproject.ui.common.collectEvents
import murat.com.saasproject.ui.common.collectWhileStarted
import murat.com.saasproject.ui.common.expiryDateText
import murat.com.saasproject.ui.common.loadRemoteImage
import murat.com.saasproject.ui.common.remainingDaysText
import murat.com.saasproject.ui.common.resolveErrorMessage
import murat.com.saasproject.ui.common.showSnackbar
import murat.com.saasproject.ui.common.viewBinding
import murat.com.saasproject.util.Formatters

class AdminProfileFragment : Fragment(R.layout.fragment_admin_profile) {

    private val binding by viewBinding(FragmentAdminProfileBinding::bind)
    private val viewModel: AdminProfileViewModel by viewModels()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.toolbar.setNavigationOnClickListener { AccountMenuBottomSheet.show(this) }
        binding.profileInfoButton.setOnClickListener {
            findNavController().navigate(R.id.action_profile_to_accountProfile)
        }
        binding.openPaymentButton.setOnClickListener {
            findNavController().navigate(R.id.action_profile_to_payment)
        }
        binding.swipeRefresh.setOnRefreshListener { viewModel.load(forceRefresh = true) }

        collectWhileStarted(viewModel.ui, ::render)
        collectWhileStarted(viewModel.isLoading) { binding.loadingOverlay.root.isVisible = it }
        collectWhileStarted(viewModel.isRefreshing) { binding.swipeRefresh.isRefreshing = it }
        collectEvents(viewModel.events) { showSnackbar(requireContext().resolveErrorMessage(it)) }

        viewModel.load()
    }

    override fun onResume() {
        super.onResume()
        if (viewModel.ui.value.business != null) {
            viewModel.load(forceRefresh = true)
        }
    }

    private fun render(ui: AdminProfileUi) {
        val business = ui.business ?: return
        binding.nameTextView.text = business.name
        val hasLogo = !business.logoURL.isNullOrBlank()
        val pad = if (hasLogo) 0 else resources.getDimensionPixelSize(R.dimen.space_xs)
        binding.logoImageView.setPadding(pad, pad, pad, pad)
        binding.logoImageView.loadRemoteImage(
            business.logoURL,
            placeholder = R.drawable.ic_business
        )

        val access = ui.access
        if (access != null) {
            binding.subscriptionTitleTextView.setText(
                if (access.canUseApp) R.string.subscription_status_active else R.string.subscription_status_inactive
            )
            binding.subscriptionRemainingTextView.text = remainingDaysText(access)
            binding.subscriptionExpiryTextView.text = expiryDateText(access.business.subscriptionExpiresAt)
        }

        bindStats(ui.stats)
    }

    private fun bindStats(stats: BusinessProfileStats) {
        binding.monthSummaryTitle.text =
            getString(R.string.admin_profile_month_summary, Formatters.monthName())
        bindRow(binding.statNewCustomer, R.string.admin_profile_new_customer, stats.newCustomersThisMonth.toString())
        bindRow(binding.statReturningCustomer, R.string.admin_profile_returning_customer, stats.returningCustomersThisMonth.toString())
        val postValue = if (stats.hasSentNotifications) {
            Formatters.groupedNumber(stats.qrScansAfterLastNotification48h ?: 0)
        } else {
            getString(R.string.empty_value)
        }
        bindRow(binding.statPostNotification, R.string.admin_profile_post_notification, postValue)

        bindRow(binding.statActiveCustomers, R.string.admin_profile_active_customers, Formatters.groupedNumber(stats.activeCustomersLast30Days))
        bindRow(binding.statTotalCustomers, R.string.admin_profile_total_customers, Formatters.groupedNumber(stats.uniqueRecipientsCount))
        val avg = stats.averageReturnIntervalDays?.takeIf { it > 0 }?.let {
            getString(R.string.stat_days, it.toInt())
        } ?: getString(R.string.empty_value)
        bindRow(binding.statAverageReturn, R.string.admin_profile_average_return, avg)
        bindRow(binding.statRewardsGiven, R.string.admin_profile_total_rewards_given, Formatters.groupedNumber(stats.totalRewardsRedeemed))
        val oneAway = if (stats.customersOnePointAway > 0) {
            getString(R.string.stat_customers, Formatters.groupedNumber(stats.customersOnePointAway))
        } else {
            "0"
        }
        bindRow(binding.statOnePointAway, R.string.admin_profile_one_point_away, oneAway)
        bindRow(binding.statTotalPoints, R.string.admin_profile_total_points, Formatters.groupedNumber(stats.totalDistributedPoints))
        bindRow(binding.statQrScanners, R.string.admin_profile_qr_scanners, Formatters.groupedNumber(stats.uniqueRecipientsCount))
        bindRow(binding.statRewardsDistributed, R.string.admin_profile_rewards_distributed, Formatters.groupedNumber(stats.totalRewardsRedeemed))
        val top = when {
            stats.topRewardRecipientCount <= 0 -> "0"
            !stats.topRewardRecipientName.isNullOrBlank() ->
                getString(R.string.stat_top_recipient, stats.topRewardRecipientName, stats.topRewardRecipientCount)
            else -> getString(R.string.stat_rewards, stats.topRewardRecipientCount)
        }
        bindRow(binding.statTopRecipient, R.string.admin_profile_top_recipient, top)
    }

    private fun bindRow(row: ItemStatRowBinding, labelRes: Int, value: String) {
        row.statLabelTextView.setText(labelRes)
        row.statValueTextView.text = value
    }
}
