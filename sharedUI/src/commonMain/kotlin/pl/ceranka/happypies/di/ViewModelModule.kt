package pl.ceranka.happypies.di

import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module
import pl.ceranka.happypies.AppViewModel
import pl.ceranka.happypies.ui.feature.media_form.FormMediaPreparer
import pl.ceranka.happypies.ui.screen.accept_invitation.AcceptInvitationViewModel
import pl.ceranka.happypies.ui.screen.add_edit_report.AddReportViewModel
import pl.ceranka.happypies.ui.screen.add_edit_report.EditReportViewModel
import pl.ceranka.happypies.ui.screen.add_material.AddMaterialViewModel
import pl.ceranka.happypies.ui.screen.client_details.ClientDetailsViewModel
import pl.ceranka.happypies.ui.screen.client_home.ClientHomeViewModel
import pl.ceranka.happypies.ui.screen.client_profile.ClientProfileViewModel
import pl.ceranka.happypies.ui.screen.client_list.ClientListViewModel
import pl.ceranka.happypies.ui.screen.client_material_details.ClientMaterialDetailsViewModel
import pl.ceranka.happypies.ui.screen.client_materials.ClientMaterialsViewModel
import pl.ceranka.happypies.ui.screen.edit_material.EditMaterialViewModel
import pl.ceranka.happypies.ui.screen.forgot_password.ForgotPasswordViewModel
import pl.ceranka.happypies.ui.screen.invitation_code.InvitationCodeViewModel
import pl.ceranka.happypies.ui.screen.invite_client.InviteClientViewModel
import pl.ceranka.happypies.ui.screen.login.LoginViewModel
import pl.ceranka.happypies.ui.screen.material_access.MaterialAccessViewModel
import pl.ceranka.happypies.ui.screen.report_details.ReportDetailsViewModel
import pl.ceranka.happypies.ui.screen.reset_password.ResetPasswordViewModel
import pl.ceranka.happypies.ui.screen.trainer_material_details.TrainerMaterialDetailsViewModel
import pl.ceranka.happypies.ui.screen.trainer_materials.TrainerMaterialsViewModel

val viewModelModule = module {
    factory { FormMediaPreparer(get(), get()) }

    viewModelOf(::AppViewModel)
    viewModelOf(::LoginViewModel)
    viewModel { ClientListViewModel(get(), get(), get()) }
    viewModelOf(::InviteClientViewModel)
    viewModelOf(::InvitationCodeViewModel)
    viewModel { params -> AcceptInvitationViewModel(get(), get(), code = params.get()) }
    viewModel { params -> ForgotPasswordViewModel(get(), initialEmail = params.get()) }
    viewModel { params -> ResetPasswordViewModel(get(), code = params.get()) }
    viewModel { params -> ClientDetailsViewModel(get(), get(), get(), clientId = params.get()) }
    viewModel { params -> ClientHomeViewModel(get(), get(), get(), get(), clientId = params.get()) }
    viewModel { params -> ClientProfileViewModel(get(), get(), clientId = params.get()) }
    viewModel { (clientId: String, reportId: String) -> ReportDetailsViewModel(get(), get(), get(), get(), clientId, reportId) }
    viewModel { params -> AddReportViewModel(get(), get(), get(), get(), clientId = params.get()) }
    viewModel { AddMaterialViewModel(get(), get(), get(), get(), get()) }
    viewModel { TrainerMaterialsViewModel(get(), get()) }
    viewModel { ClientMaterialsViewModel(get(), get()) }
    viewModel { (materialId: String) -> TrainerMaterialDetailsViewModel(get(), materialId) }
    viewModel { (materialId: String) -> ClientMaterialDetailsViewModel(get(), materialId) }
    viewModel { (materialId: String) -> EditMaterialViewModel(get(), get(), get(), materialId) }
    viewModel { (materialId: String) -> MaterialAccessViewModel(get(), get(), materialId) }
    viewModel { params -> EditReportViewModel(get(), get(), get(), get(), reportId = params.get()) }
}